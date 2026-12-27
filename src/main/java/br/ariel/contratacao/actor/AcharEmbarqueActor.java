package br.ariel.contratacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dominio.Embarque;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Vazio também quando o embarque é de outro cliente: quem pergunta não fica sabendo que ele existe. */
@Component
public class AcharEmbarqueActor {

    private final IEmbarqueDAO embarques;
    private final Identidade identidade;

    AcharEmbarqueActor(IEmbarqueDAO embarques, Identidade identidade) {
        this.embarques = embarques;
        this.identidade = identidade;
    }

    public Optional<Embarque> executar(long id) {
        return embarques.buscar(id).filter(e -> identidade.podeVer(e.clienteId()));
    }
}
