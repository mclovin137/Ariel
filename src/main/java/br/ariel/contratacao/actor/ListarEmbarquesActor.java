package br.ariel.contratacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.contratacao.builder.EmbarqueBuilder;
import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dto.EmbarqueDTO;
import java.util.List;
import org.springframework.stereotype.Component;

/** O cliente vê os dele; o operador, todos. */
@Component
public class ListarEmbarquesActor {

    private static final int LIMITE = 200;

    private final IEmbarqueDAO embarques;
    private final EmbarqueBuilder builder;
    private final Identidade identidade;

    ListarEmbarquesActor(IEmbarqueDAO embarques, EmbarqueBuilder builder, Identidade identidade) {
        this.embarques = embarques;
        this.builder = builder;
        this.identidade = identidade;
    }

    public List<EmbarqueDTO> executar() {
        return embarques.listar(identidade.atual().clienteId(), LIMITE).stream().map(builder::resposta).toList();
    }
}
