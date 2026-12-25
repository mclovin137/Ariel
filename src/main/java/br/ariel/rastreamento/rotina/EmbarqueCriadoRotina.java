package br.ariel.rastreamento.rotina;

import br.ariel.contratacao.dominio.EmbarqueCriado;
import br.ariel.rastreamento.actor.IniciarRastreamentoActor;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
class EmbarqueCriadoRotina {

    private final IniciarRastreamentoActor iniciar;

    EmbarqueCriadoRotina(IniciarRastreamentoActor iniciar) {
        this.iniciar = iniciar;
    }

    @ApplicationModuleListener(id = "rastreamento.embarque-criado")
    void aoContratar(EmbarqueCriado e) {
        iniciar.executar(e.embarqueId());
    }
}
