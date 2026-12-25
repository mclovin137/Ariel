package br.ariel.notificacao;

import br.ariel.Cenario;
import br.ariel.notificacao.actor.ConfigurarPreferenciasActor;
import br.ariel.notificacao.dto.PreferenciaDTO;
import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Grava preferências como o próprio cliente faria. */
@Component
class Preferencias {

    private final ConfigurarPreferenciasActor configurar;

    Preferencias(ConfigurarPreferenciasActor configurar) {
        this.configurar = configurar;
    }

    void configurar(long clienteId, List<PreferenciaDTO> itens) {
        Cenario.entrarComo(clienteId);
        try {
            configurar.executar(null, itens);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
