package br.ariel.notificacao.rotina;

import br.ariel.notificacao.actor.ContarParadosActor;
import br.ariel.notificacao.actor.DespacharAvisosActor;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.modulith.events.FailedEventPublications;
import org.springframework.modulith.events.ResubmissionOptions;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** O relógio do módulo: despacha avisos e reenvia eventos entre módulos que não terminaram. */
@Component
@EnableScheduling
class DespachoRotina {

    private final DespacharAvisosActor despachar;
    private final FailedEventPublications eventos;

    DespachoRotina(DespacharAvisosActor despachar, FailedEventPublications eventos, ContarParadosActor parados,
                   MeterRegistry metricas) {
        this.despachar = despachar;
        this.eventos = eventos;
        Gauge.builder("ariel.envios.falhos", parados, ContarParadosActor::enviosFalhos).register(metricas);
        Gauge.builder("ariel.eventos.parados", parados, ContarParadosActor::eventosParados).register(metricas);
    }

    @Scheduled(fixedDelayString = "${ariel.notificacao.intervalo:1s}")
    void despachar() {
        despachar.executar();
    }

    @Scheduled(fixedDelayString = "${ariel.eventos.intervalo:1m}")
    void reenviarEventos() {   // eventos interrompidos viram FAILED pelo monitor de staleness (application.yaml)
        eventos.resubmit(ResubmissionOptions.defaults());
    }
}
