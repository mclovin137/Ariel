package br.ariel.notificacao;

import br.ariel.notificacao.dao.EnvioDAO;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Passa os avisos vencidos da tabela para a fila e reenvia eventos entre módulos que não terminaram. */
@Component
@EnableScheduling
class Despachante {

    private static final Logger LOG = LoggerFactory.getLogger(Despachante.class);
    private static final int LOTE = 100;
    private static final Duration PRAZO_NA_FILA = Duration.ofMinutes(5);

    private final EnvioDAO envios;
    private final Fila fila;
    private final TransactionTemplate transacao;
    private final FailedEventPublications eventos;

    Despachante(EnvioDAO envios, Fila fila, TransactionTemplate transacao, FailedEventPublications eventos,
                MeterRegistry metricas) {
        this.envios = envios;
        this.fila = fila;
        this.transacao = transacao;
        this.eventos = eventos;
        Gauge.builder("ariel.envios.falhos", envios, EnvioDAO::falhos).register(metricas);
        Gauge.builder("ariel.eventos.parados", envios, EnvioDAO::eventosParados).register(metricas);
    }

    @Scheduled(fixedDelayString = "${ariel.notificacao.intervalo:1s}")
    void despachar() {
        // Marca antes de publicar: se o processo cair no meio, o prazo vence e o aviso volta a sair.
        var lote = transacao.execute(t -> {
            var separados = envios.separar(LOTE);
            separados.forEach(e -> envios.marcarNaFila(e.id(), PRAZO_NA_FILA));
            return separados;
        });
        for (var envio : lote) {
            try {
                fila.publicar(envio.id());
            } catch (AmqpException | IllegalStateException e) {
                LOG.warn("fila indisponível; {} aviso(s) esperam no banco", lote.size());
                lote.subList(lote.indexOf(envio), lote.size()).forEach(r -> envios.marcarNaFila(r.id(), Duration.ofSeconds(5)));
                return;
            }
        }
    }

    @Scheduled(fixedDelayString = "${ariel.eventos.intervalo:1m}")
    void reenviarEventos() {   // eventos interrompidos viram FAILED pelo monitor de staleness (application.yaml)
        eventos.resubmit(ResubmissionOptions.defaults());
    }
}
