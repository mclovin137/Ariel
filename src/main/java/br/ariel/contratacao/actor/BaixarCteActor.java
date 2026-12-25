package br.ariel.contratacao.actor;

import br.ariel.contratacao.dao.EmbarqueDAO;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BaixarCteActor {

    private final AcharEmbarqueActor achar;
    private final EmbarqueDAO embarques;

    BaixarCteActor(AcharEmbarqueActor achar, EmbarqueDAO embarques) {
        this.achar = achar;
        this.embarques = embarques;
    }

    public Optional<String> executar(long embarqueId) {
        return achar.executar(embarqueId).map(e -> embarques.xml(e.id()));
    }
}
