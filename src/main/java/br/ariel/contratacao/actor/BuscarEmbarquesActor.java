package br.ariel.contratacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.comum.builder.PaginaBuilder;
import br.ariel.comum.dominio.CursorNumerico;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.comum.dto.PaginaDTO;
import br.ariel.contratacao.builder.EmbarqueBuilder;
import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dto.EmbarqueDTO;
import org.springframework.stereotype.Component;

/** Só embarques que o usuário pode ver; de outro cliente, a lista vem vazia. */
@Component
public class BuscarEmbarquesActor {

    private final IEmbarqueDAO embarques;
    private final EmbarqueBuilder builder;
    private final Identidade identidade;

    BuscarEmbarquesActor(IEmbarqueDAO embarques, EmbarqueBuilder builder, Identidade identidade) {
        this.embarques = embarques;
        this.builder = builder;
        this.identidade = identidade;
    }

    public PaginaDTO<EmbarqueDTO> executar(String chaveCte, Long numeroNota, String cursor, Integer limite) {
        if ((chaveCte == null) == (numeroNota == null)) {
            throw new IllegalArgumentException("informe a chave do CT-e ou o número da nota");
        }
        var achados = chaveCte == null
                ? embarques.porNumeroDaNota(numeroNota, identidade.atual().clienteId(), CursorNumerico.ler(cursor),
                        Limite.de(limite))
                : new Pagina<>(embarques.porChave(chaveCte).filter(e -> identidade.podeVer(e.clienteId())).stream().toList(),
                        null);
        return PaginaBuilder.resposta(achados, builder::resposta);
    }
}
