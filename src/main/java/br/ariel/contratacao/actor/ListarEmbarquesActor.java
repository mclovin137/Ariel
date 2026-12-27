package br.ariel.contratacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.comum.builder.PaginaBuilder;
import br.ariel.comum.dominio.CursorNumerico;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dto.PaginaDTO;
import br.ariel.contratacao.builder.EmbarqueBuilder;
import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dto.EmbarqueDTO;
import org.springframework.stereotype.Component;

/** O cliente vê os dele; o operador, todos. */
@Component
public class ListarEmbarquesActor {

    private final IEmbarqueDAO embarques;
    private final EmbarqueBuilder builder;
    private final Identidade identidade;

    ListarEmbarquesActor(IEmbarqueDAO embarques, EmbarqueBuilder builder, Identidade identidade) {
        this.embarques = embarques;
        this.builder = builder;
        this.identidade = identidade;
    }

    public PaginaDTO<EmbarqueDTO> executar(String cursor, Integer limite) {
        return PaginaBuilder.resposta(embarques.listar(identidade.atual().clienteId(), CursorNumerico.ler(cursor),
                Limite.de(limite)), builder::resposta);
    }
}
