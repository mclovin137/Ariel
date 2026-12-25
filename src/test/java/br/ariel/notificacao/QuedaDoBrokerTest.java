package br.ariel.notificacao;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

import br.ariel.Cenario;
import br.ariel.TesteIntegrado;
import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.Preferencia;
import br.ariel.rastreamento.actor.ReceberActor;
import br.ariel.rastreamento.actor.RegistrarOcorrenciaActor;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import br.ariel.rastreamento.dominio.Ocorrencia;
import br.ariel.tarifacao.dominio.Rota;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Critério da etapa 5: derrubar o broker durante o envio não perde aviso. Precisa de um RabbitMQ real. */
@TesteIntegrado
class QuedaDoBrokerTest {

    private static final int AVISOS = 30;
    private static final Destinos DESTINOS = new Destinos();
    private static final Tomada BROKER = new Tomada(
            Optional.ofNullable(System.getenv("RABBIT_HOST")).orElse("localhost"), 5672);

    @Autowired
    private Notificacao notificacao;
    @Autowired
    private ReceberActor receber;
    @Autowired
    private RegistrarOcorrenciaActor registrar;
    @Autowired
    private Cenario cenario;
    @Autowired
    private JdbcClient jdbc;

    @DynamicPropertySource
    static void broker(DynamicPropertyRegistry r) {
        r.add("ariel.fila", () -> "rabbit");
        r.add("spring.rabbitmq.host", () -> "127.0.0.1");
        r.add("spring.rabbitmq.port", BROKER::portaLocal);
    }

    @AfterAll
    static void fechar() throws Exception {
        BROKER.close();
        DESTINOS.close();
    }

    @Test
    void nenhumAvisoSePerdeQuandoOBrokerCaiNoMeio() {
        var rota = new Rota("MT", "MS");
        long transportadora = cenario.transportadora("Queda", rota, 50, 5);
        long cliente = cenario.cliente("Loja");
        notificacao.configurarPreferencias(cliente,
                List.of(new Preferencia(CodigoOcorrencia.ENTREGUE, Canal.WEBHOOK, DESTINOS.urlWebhook())));
        var esperados = new HashSet<String>();
        for (int i = 0; i < AVISOS; i++) {
            if (i == AVISOS / 3) {
                BROKER.desligar();
            }
            var e = cenario.embarque(cliente, rota, cenario.nota(cliente));
            long recebimento = receber.executar(CanalDeEntrada.WEBHOOK, transportadora, "teste");
            registrar.porChave(recebimento, transportadora, e.chaveCte(),
                    new Ocorrencia(5, LocalDateTime.of(2026, 12, 24, 14, 30), ""));
            esperados.add(e.chaveCte());
        }
        await().atMost(Duration.ofSeconds(20)).until(() -> contar("PENDENTE") + contar("NA_FILA") >= AVISOS / 3);
        BROKER.ligar();

        await().atMost(Duration.ofSeconds(60)).untilAsserted(() -> {
            var recebidos = new HashSet<String>();
            DESTINOS.webhooks.forEach(w -> recebidos.add(w.replaceAll(".*\"chaveCte\":\"([^\"]+)\".*", "$1")));
            assertEquals(esperados, recebidos);
            assertEquals(AVISOS, contar("ENVIADO"));
        });
    }

    private long contar(String estado) {
        return jdbc.sql("select count(*) from notificacao.envio where estado = ?").param(estado).query(Long.class).single();
    }
}
