package br.ariel.notificacao.actor;

import br.ariel.notificacao.dao.IEnvioDAO;
import org.springframework.stereotype.Component;

/** Números que os alertas acompanham. */
@Component
public class ContarParadosActor {

    private final IEnvioDAO envios;

    ContarParadosActor(IEnvioDAO envios) {
        this.envios = envios;
    }

    public long enviosFalhos() {
        return envios.falhos();
    }

    public long eventosParados() {
        return envios.eventosParados();
    }
}
