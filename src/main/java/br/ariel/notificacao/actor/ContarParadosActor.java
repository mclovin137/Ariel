package br.ariel.notificacao.actor;

import br.ariel.notificacao.dao.EnvioDAO;
import org.springframework.stereotype.Component;

/** Números que os alertas acompanham. */
@Component
public class ContarParadosActor {

    private final EnvioDAO envios;

    ContarParadosActor(EnvioDAO envios) {
        this.envios = envios;
    }

    public long enviosFalhos() {
        return envios.falhos();
    }

    public long eventosParados() {
        return envios.eventosParados();
    }
}
