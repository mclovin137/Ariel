package br.ariel.contratacao.actor;

import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Uso entre módulos, sem usuário: quem chama já autenticou a transportadora. */
@Component
public class LocalizarEmbarqueActor {

    private final IEmbarqueDAO embarques;

    LocalizarEmbarqueActor(IEmbarqueDAO embarques) {
        this.embarques = embarques;
    }

    public Optional<Embarque> porChave(String chaveCte) {
        return embarques.porChave(chaveCte);
    }

    public Optional<Embarque> porNota(NotaFiscal nota) {
        return embarques.porNota(nota);
    }
}
