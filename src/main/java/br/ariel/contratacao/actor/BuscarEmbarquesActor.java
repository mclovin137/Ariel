package br.ariel.contratacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.contratacao.builder.EmbarqueBuilder;
import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dto.EmbarqueDTO;
import java.util.List;
import org.springframework.stereotype.Component;

/** Só embarques que o usuário pode ver; de outro cliente, a lista vem vazia. */
@Component
public class BuscarEmbarquesActor {

    private static final int LIMITE = 20;

    private final IEmbarqueDAO embarques;
    private final EmbarqueBuilder builder;
    private final Identidade identidade;

    BuscarEmbarquesActor(IEmbarqueDAO embarques, EmbarqueBuilder builder, Identidade identidade) {
        this.embarques = embarques;
        this.builder = builder;
        this.identidade = identidade;
    }

    public List<EmbarqueDTO> executar(String chaveCte, Long numeroNota) {
        if ((chaveCte == null) == (numeroNota == null)) {
            throw new IllegalArgumentException("informe a chave do CT-e ou o número da nota");
        }
        var achados = chaveCte == null
                ? embarques.porNumeroDaNota(numeroNota, identidade.atual().clienteId(), LIMITE)
                : embarques.porChave(chaveCte).filter(e -> identidade.podeVer(e.clienteId())).stream().toList();
        return achados.stream().map(builder::resposta).toList();
    }
}
