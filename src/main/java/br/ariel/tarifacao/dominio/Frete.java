package br.ariel.tarifacao.dominio;

import java.util.List;

/** Preço calculado. A soma dos itens é sempre igual ao total; tabela, versão e regra permitem reproduzi-lo. */
public record Frete(long tabelaId, int versaoTabela, int versaoRegra, long pesoTaxadoKg, List<ItemFrete> itens,
                    long totalCentavos, int prazoDiasUteis) {

    public Frete {
        itens = List.copyOf(itens);
    }
}
