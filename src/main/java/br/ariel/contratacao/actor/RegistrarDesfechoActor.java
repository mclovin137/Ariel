package br.ariel.contratacao.actor;

import br.ariel.contratacao.dao.EmbarqueDAO;
import org.springframework.stereotype.Component;

/** Alimenta o desempenho usado no ranking. */
@Component
public class RegistrarDesfechoActor {

    private final EmbarqueDAO embarques;

    RegistrarDesfechoActor(EmbarqueDAO embarques) {
        this.embarques = embarques;
    }

    public void executar(long embarqueId, boolean noPrazo) {
        embarques.registrarDesfecho(embarqueId, noPrazo);
    }
}
