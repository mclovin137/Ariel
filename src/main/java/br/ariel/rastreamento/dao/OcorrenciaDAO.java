package br.ariel.rastreamento.dao;

import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import br.ariel.rastreamento.dominio.FatoRegistrado;
import br.ariel.rastreamento.dominio.Ocorrencia;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class OcorrenciaDAO {

    private final JdbcClient jdbc;

    OcorrenciaDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Falso quando o mesmo fato já tinha chegado, por qualquer canal. */
    public boolean gravar(long embarqueId, String chaveCte, Ocorrencia o, long recebimentoId) {
        return jdbc.sql("""
                insert into rastreamento.ocorrencia (embarque_id, chave_cte, codigo, em, descricao, recebimento_id,
                    fora_de_ordem)
                select :e, :k, :c, :em, :d, :r,
                       exists (select from rastreamento.ocorrencia where embarque_id = :e and em > :em)
                on conflict on constraint fato_unico do nothing""")
                .param("e", embarqueId).param("k", chaveCte).param("c", o.codigo()).param("em", o.em())
                .param("d", o.descricao()).param("r", recebimentoId).update() == 1;
    }

    /** Os mais recentes, em ordem de acontecimento: passado o limite, quem sai é o fato antigo. */
    public List<FatoRegistrado> listar(long embarqueId, int limite) {
        return jdbc.sql("""
                select * from (
                select o.id, o.codigo, o.em, o.descricao, r.canal, o.fora_de_ordem
                  from rastreamento.ocorrencia o join rastreamento.recebimento r on r.id = o.recebimento_id
                 where o.embarque_id = ? order by o.em desc, o.id desc limit ?) recentes order by em, id""").params(embarqueId, limite)
                .query((rs, i) -> new FatoRegistrado(rs.getInt("codigo"),
                        CodigoOcorrencia.de(rs.getInt("codigo")).map(Enum::name).orElse("DESCONHECIDO"),
                        rs.getObject("em", LocalDateTime.class), rs.getString("descricao"), rs.getString("canal"),
                        rs.getBoolean("fora_de_ordem"))).list();
    }
}
