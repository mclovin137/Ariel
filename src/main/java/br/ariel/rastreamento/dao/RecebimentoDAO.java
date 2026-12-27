package br.ariel.rastreamento.dao;

import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.RecebimentoEmRevisao;
import br.ariel.rastreamento.dominio.Resultado;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RecebimentoDAO implements IRecebimentoDAO {

    private final JdbcClient jdbc;

    RecebimentoDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long criar(CanalDeEntrada canal, long transportadoraId, String conteudo) {
        return jdbc.sql("""
                insert into rastreamento.recebimento (canal, transportadora_id, conteudo) values (?, ?, ?)
                returning id""").params(canal.name(), transportadoraId, conteudo).query(Long.class).single();
    }

    @Override
    public void concluir(long id, Resultado resultado, String motivo) {
        jdbc.sql("update rastreamento.recebimento set resultado = ?, motivo = ? where id = ?")
                .params(resultado.name(), motivo, id).update();
    }

    @Override
    public List<RecebimentoEmRevisao> emRevisao(int limite) {
        return jdbc.sql("""
                select id, canal, transportadora_id, coalesce(motivo, 'processamento não terminou') motivo, conteudo
                  from rastreamento.recebimento
                 where resultado = 'REVISAO' or (resultado is null and recebido_em < now() - interval '1 minute')
                 order by id desc limit ?""").param(limite).query(RecebimentoEmRevisao.class).list();
    }
}
