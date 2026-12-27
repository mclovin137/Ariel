package br.ariel.contratacao.actor;

import br.ariel.contratacao.dao.IEmbarqueDAO;
import org.springframework.stereotype.Component;

/** Alimenta o desempenho usado no ranking. */
@Component
public class RegistrarDesfechoActor {

    private final IEmbarqueDAO embarques;

    RegistrarDesfechoActor(IEmbarqueDAO embarques) {
        this.embarques = embarques;
    }

    public void executar(long embarqueId, boolean noPrazo) {
        embarques.registrarDesfecho(embarqueId, noPrazo);
    }
}
