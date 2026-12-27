package br.ariel.rastreamento.actor;

import br.ariel.comum.builder.PaginaBuilder;
import br.ariel.comum.dominio.CursorNumerico;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dto.PaginaDTO;
import br.ariel.rastreamento.builder.LinhaDoTempoBuilder;
import br.ariel.rastreamento.dao.IRecebimentoDAO;
import br.ariel.rastreamento.dto.EmRevisaoDTO;
import org.springframework.stereotype.Component;

@Component
public class ListarEmRevisaoActor {

    private final IRecebimentoDAO recebimentos;
    private final LinhaDoTempoBuilder builder;

    ListarEmRevisaoActor(IRecebimentoDAO recebimentos, LinhaDoTempoBuilder builder) {
        this.recebimentos = recebimentos;
        this.builder = builder;
    }

    public PaginaDTO<EmRevisaoDTO> executar(String cursor, Integer limite) {
        return PaginaBuilder.resposta(recebimentos.emRevisao(CursorNumerico.ler(cursor), Limite.de(limite)), builder::resposta);
    }
}
