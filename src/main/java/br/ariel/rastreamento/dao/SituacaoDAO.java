package br.ariel.rastreamento.dao;

import br.ariel.rastreamento.dominio.EstadoEmbarque;
import br.ariel.rastreamento.dominio.SituacaoEmbarque;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class SituacaoDAO implements ISituacaoDAO {

    private final JdbcClient jdbc;

    SituacaoDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void iniciar(long embarqueId) {
        jdbc.sql("""
                insert into rastreamento.situacao (embarque_id, estado, atraso, avaria, em_revisao)
                values (?, ?, false, false, false) on conflict do nothing""")
                .params(embarqueId, EstadoEmbarque.CTE_AUTORIZADO.name()).update();
    }

    @Override
    public SituacaoEmbarque travar(long embarqueId) {
        return buscar(embarqueId, " for update");
    }

    @Override
    public SituacaoEmbarque buscar(long embarqueId) {
        return buscar(embarqueId, "");
    }

    private SituacaoEmbarque buscar(long embarqueId, String trava) {
        return jdbc.sql("select estado, atraso, avaria, em_revisao from rastreamento.situacao where embarque_id = ?" + trava)
                .param(embarqueId).query(SituacaoEmbarque.class).optional().orElseGet(SituacaoEmbarque::inicial);
    }

    @Override
    public void atualizar(long embarqueId, SituacaoEmbarque s) {
        jdbc.sql("update rastreamento.situacao set estado = ?, atraso = ?, avaria = ?, em_revisao = ? where embarque_id = ?")
                .params(s.estado().name(), s.atraso(), s.avaria(), s.emRevisao(), embarqueId).update();
    }
}
