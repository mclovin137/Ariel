package br.ariel.rastreamento;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class Registros {

    record ItemLinhaDoTempo(int codigo, String fato, LocalDateTime em, String descricao, String canal,
                            boolean foraDeOrdem) {
    }

    record EmRevisao(long id, String canal, long transportadoraId, String motivo, String conteudo) {
    }

    private final JdbcClient jdbc;

    Registros(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    long receber(String canal, long transportadoraId, String conteudo) {
        return jdbc.sql("""
                insert into rastreamento.recebimento (canal, transportadora_id, conteudo) values (?, ?, ?)
                returning id""").params(canal, transportadoraId, conteudo).query(Long.class).single();
    }

    void concluir(long recebimentoId, Rastreamento.Resultado resultado, String motivo) {
        jdbc.sql("update rastreamento.recebimento set resultado = ?, motivo = ? where id = ?")
                .params(resultado.name(), motivo, recebimentoId).update();
    }

    List<EmRevisao> emRevisao() {
        return jdbc.sql("""
                select id, canal, transportadora_id, coalesce(motivo, 'processamento não terminou') motivo, conteudo
                  from rastreamento.recebimento
                 where resultado = 'REVISAO' or (resultado is null and recebido_em < now() - interval '1 minute')
                 order by id desc limit 200""").query(EmRevisao.class).list();
    }

    void iniciar(long embarqueId) {
        jdbc.sql("""
                insert into rastreamento.situacao (embarque_id, estado, atraso, avaria, em_revisao)
                values (?, ?, false, false, false) on conflict do nothing""")
                .params(embarqueId, EstadoEmbarque.CTE_AUTORIZADO.name()).update();
    }

    /** A trava põe em fila as ocorrências simultâneas do mesmo embarque. */
    SituacaoEmbarque travar(long embarqueId) {
        return situacao(embarqueId, " for update");
    }

    SituacaoEmbarque situacao(long embarqueId) {
        return situacao(embarqueId, "");
    }

    private SituacaoEmbarque situacao(long embarqueId, String trava) {
        return jdbc.sql("select estado, atraso, avaria, em_revisao from rastreamento.situacao where embarque_id = ?" + trava)
                .param(embarqueId).query(SituacaoEmbarque.class).optional().orElseGet(SituacaoEmbarque::inicial);
    }

    void atualizar(long embarqueId, SituacaoEmbarque s) {
        jdbc.sql("update rastreamento.situacao set estado = ?, atraso = ?, avaria = ?, em_revisao = ? where embarque_id = ?")
                .params(s.estado().name(), s.atraso(), s.avaria(), s.emRevisao(), embarqueId).update();
    }

    /** Falso quando o mesmo fato já tinha chegado, por qualquer canal. */
    boolean gravar(long embarqueId, String chaveCte, Ocorrencia o, long recebimentoId) {
        return jdbc.sql("""
                insert into rastreamento.ocorrencia (embarque_id, chave_cte, codigo, em, descricao, recebimento_id,
                    fora_de_ordem)
                select :e, :k, :c, :em, :d, :r,
                       exists (select from rastreamento.ocorrencia where embarque_id = :e and em > :em)
                on conflict on constraint fato_unico do nothing""")
                .param("e", embarqueId).param("k", chaveCte).param("c", o.codigo()).param("em", o.em())
                .param("d", o.descricao()).param("r", recebimentoId).update() == 1;
    }

    List<ItemLinhaDoTempo> linhaDoTempo(long embarqueId) {
        return jdbc.sql("""
                select o.codigo, o.em, o.descricao, r.canal, o.fora_de_ordem
                  from rastreamento.ocorrencia o join rastreamento.recebimento r on r.id = o.recebimento_id
                 where o.embarque_id = ? order by o.em, o.id""").param(embarqueId)
                .query((rs, i) -> new ItemLinhaDoTempo(rs.getInt("codigo"),
                        CodigoOcorrencia.de(rs.getInt("codigo")).map(Enum::name).orElse("DESCONHECIDO"),
                        rs.getObject("em", LocalDateTime.class), rs.getString("descricao"), rs.getString("canal"),
                        rs.getBoolean("fora_de_ordem"))).list();
    }
}
