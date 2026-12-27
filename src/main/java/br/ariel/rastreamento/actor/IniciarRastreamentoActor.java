package br.ariel.rastreamento.actor;

import br.ariel.rastreamento.dao.ISituacaoDAO;
import org.springframework.stereotype.Component;

@Component
public class IniciarRastreamentoActor {

    private final ISituacaoDAO situacoes;

    IniciarRastreamentoActor(ISituacaoDAO situacoes) {
        this.situacoes = situacoes;
    }

    public void executar(long embarqueId) {
        situacoes.iniciar(embarqueId);
    }
}
