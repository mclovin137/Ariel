package br.ariel.notificacao;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

import br.ariel.Cenario;
import br.ariel.TesteIntegrado;
import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dto.PreferenciaDTO;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import java.time.Duration;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;

/** Um evento que ficou pendente antes da mudança de pacotes ainda vira aviso depois da migração V8. */
@TesteIntegrado
class EventoDaVersaoAnteriorTest {

    private static final int EMBARQUE = 987_654;

    @Autowired
    private Preferencias preferencias;
    @Autowired
    private Cenario cenario;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private DataSource banco;
    @Autowired
    private FailedEventPublications pendentes;

    @Test
    void eventoPendenteEEntregueDepoisDaMigracao() throws Exception {
        long cliente = cenario.cliente("Pendente");
        preferencias.configurar(cliente,
                List.of(new PreferenciaDTO(CodigoOcorrencia.ENTREGUE, Canal.EMAIL, "loja@cliente.test")));
        jdbc.sql("""
                insert into eventos.event_publication (id, event_type, listener_id, publication_date, serialized_event, status,
                    completion_attempts)
                values (gen_random_uuid(), 'br.ariel.rastreamento.EmbarqueMudouDeEstado',
                    'br.ariel.notificacao.Notificacao.aoMudar(br.ariel.rastreamento.EmbarqueMudouDeEstado)',
                    now() - interval '1 hour', ?, 'FAILED', 1)""").param("""
                {"id":"76acfa0a-4f2a-449e-89b1-0ff45f36bd0b","embarqueId":%d,"clienteId":%d,"chaveCte":"x","fato":"ENTREGUE",\
                "em":"2026-12-24T08:00:00"}""".formatted(EMBARQUE, cliente)).update();

        try (var conexao = banco.getConnection()) {
            ScriptUtils.executeSqlScript(conexao, new ClassPathResource("db/migration/V8__eventos_em_camadas.sql"));
        }
        pendentes.resubmit(ResubmissionOptions.defaults());

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> assertEquals(1,
                jdbc.sql("select count(*) from notificacao.envio where embarque_id = ?").param(EMBARQUE).query(Long.class)
                        .single()));
    }
}
