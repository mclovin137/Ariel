package br.ariel.notificacao.dao;

import br.ariel.notificacao.dominio.Aviso;
import br.ariel.notificacao.dominio.Envio;
import br.ariel.notificacao.dominio.Preferencia;
import br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class EnvioDAO implements IEnvioDAO {

    static final int MAX_TENTATIVAS = 5;
    private static final String COLUNAS = "id, embarque_id, canal, destino, assunto, corpo, estado, tentativas";

    private final JdbcClient jdbc;

    EnvioDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void agendar(EmbarqueMudouDeEstado e, Preferencia p, Aviso aviso) {
        jdbc.sql("""
                insert into notificacao.envio (id, evento_id, cliente_id, embarque_id, canal, destino, assunto, corpo)
                values (?, ?, ?, ?, ?, ?, ?, ?) on conflict (evento_id, canal, destino) do nothing""")
                .params(UUID.randomUUID(), e.id(), e.clienteId(), e.embarqueId(), p.canal().name(), p.destino(),
                        aviso.assunto(), aviso.corpo()).update();
    }

    @Override
    public List<Envio> separar(int limite) {
        return jdbc.sql("select " + COLUNAS + """
                  from notificacao.envio where estado in ('PENDENTE', 'NA_FILA') and proxima_em <= now()
                 order by proxima_em limit ? for update skip locked""").param(limite).query(Envio.class).list();
    }

    @Override
    public void marcarNaFila(UUID id, Duration prazoDeResposta) {
        jdbc.sql("""
                update notificacao.envio set estado = 'NA_FILA', proxima_em = now() + ? * interval '1 second',
                       atualizado_em = now() where id = ? and estado <> 'ENVIADO'""")
                .params(prazoDeResposta.toSeconds(), id).update();
    }

    @Override
    public Optional<Envio> buscar(UUID id) {
        return jdbc.sql("select " + COLUNAS + " from notificacao.envio where id = ?").param(id)
                .query(Envio.class).optional();
    }

    @Override
    public void marcarEnviado(UUID id) {
        jdbc.sql("update notificacao.envio set estado = 'ENVIADO', atualizado_em = now() where id = ?").param(id).update();
    }

    @Override
    public void registrarFalha(UUID id) {
        jdbc.sql("""
                update notificacao.envio
                   set tentativas = tentativas + 1, atualizado_em = now(),
                       estado = case when tentativas + 1 >= ? then 'FALHOU' else 'PENDENTE' end,
                       proxima_em = now() + (tentativas + 1) * (tentativas + 1) * interval '10 seconds'
                 where id = ? and estado <> 'ENVIADO'""").params(MAX_TENTATIVAS, id).update();
    }

    @Override
    public List<Envio> doCliente(Long clienteId, int limite) {
        return jdbc.sql("select " + COLUNAS + """
                  from notificacao.envio where cast(:c as bigint) is null or cliente_id = :c
                 order by atualizado_em desc limit :l""").param("c", clienteId).param("l", limite).query(Envio.class).list();
    }

    @Override
    public long falhos() {
        return jdbc.sql("select count(*) from notificacao.envio where estado = 'FALHOU'").query(Long.class).single();
    }

    @Override
    public long eventosParados() {
        return jdbc.sql("""
                select count(*) from eventos.event_publication
                 where completion_date is null and publication_date < now() - interval '5 minutes'""")
                .query(Long.class).single();
    }
}
