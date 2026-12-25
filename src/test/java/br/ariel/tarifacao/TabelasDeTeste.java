package br.ariel.tarifacao;

import br.ariel.tarifacao.dominio.FaixaPeso;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.TabelaFrete;
import java.util.List;

/** Tabela fictícia "Ventania Express" do caderno, rota GO → SP. */
final class TabelasDeTeste {

    private TabelasDeTeste() {
    }

    static FaixasPeso faixas() {
        return new FaixasPeso(List.of(new FaixaPeso(0, 100L, 95), new FaixaPeso(100, 500L, 78),
                new FaixaPeso(500, 2_000L, 62), new FaixaPeso(2_000, null, 51)));
    }

    static TabelaFrete ventania() {
        return new TabelaFrete(1, 1, faixas(), 9_000, 30, 15, 450, 0, 3);
    }
}
