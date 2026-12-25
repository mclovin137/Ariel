package br.ariel.rastreamento.actor;

import br.ariel.rastreamento.dao.SituacaoDAO;
import org.springframework.stereotype.Component;

@Component
public class IniciarRastreamentoActor {

    private final SituacaoDAO situacoes;

    IniciarRastreamentoActor(SituacaoDAO situacoes) {
        this.situacoes = situacoes;
    }

    public void executar(long embarqueId) {
        situacoes.iniciar(embarqueId);
    }
}
