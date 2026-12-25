package br.ariel.notificacao.dao;

import br.ariel.notificacao.dominio.Preferencia;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PreferenciaDAO {

    private final JdbcClient jdbc;

    PreferenciaDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Sem limite aqui: a gravação não deixa passar de vinte por cliente. */
    public List<Preferencia> listar(long clienteId) {
        return jdbc.sql("select fato, canal, destino from notificacao.preferencia where cliente_id = ? order by id")
                .param(clienteId).query(Preferencia.class).list();
    }

    public void substituir(long clienteId, List<Preferencia> novas) {
        jdbc.sql("delete from notificacao.preferencia where cliente_id = ?").param(clienteId).update();
        for (var p : novas) {
            jdbc.sql("""
                    insert into notificacao.preferencia (cliente_id, fato, canal, destino) values (?, ?, ?, ?)
                    on conflict do nothing""")
                    .params(clienteId, p.fato().name(), p.canal().name(), p.destino()).update();
        }
    }
}
