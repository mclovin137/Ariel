package br.ariel.acesso.actor;

import br.ariel.acesso.dto.EuDTO;
import br.ariel.acesso.integracao.Identidade;
import org.springframework.stereotype.Component;

@Component
public class ConsultarEuActor {

    private final Identidade identidade;

    ConsultarEuActor(Identidade identidade) {
        this.identidade = identidade;
    }

    public EuDTO executar() {
        var usuario = identidade.atual();
        return new EuDTO(usuario.getUsername(), usuario.papel(), usuario.clienteId());
    }
}
