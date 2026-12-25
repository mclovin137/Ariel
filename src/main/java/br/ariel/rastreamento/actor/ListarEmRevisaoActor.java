package br.ariel.rastreamento.actor;

import br.ariel.rastreamento.builder.LinhaDoTempoBuilder;
import br.ariel.rastreamento.dao.RecebimentoDAO;
import br.ariel.rastreamento.dto.EmRevisaoDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ListarEmRevisaoActor {

    private static final int LIMITE = 200;

    private final RecebimentoDAO recebimentos;
    private final LinhaDoTempoBuilder builder;

    ListarEmRevisaoActor(RecebimentoDAO recebimentos, LinhaDoTempoBuilder builder) {
        this.recebimentos = recebimentos;
        this.builder = builder;
    }

    public List<EmRevisaoDTO> executar() {
        return recebimentos.emRevisao(LIMITE).stream().map(builder::resposta).toList();
    }
}
