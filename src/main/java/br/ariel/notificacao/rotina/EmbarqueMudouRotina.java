package br.ariel.notificacao.rotina;

import br.ariel.notificacao.actor.AgendarAvisosActor;
import br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class EmbarqueMudouRotina {

    private final AgendarAvisosActor agendar;

    EmbarqueMudouRotina(AgendarAvisosActor agendar) {
        this.agendar = agendar;
    }

    @ApplicationModuleListener(id = "notificacao.embarque-mudou")
    void aoMudar(EmbarqueMudouDeEstado e) {
        agendar.executar(e);
    }
}
