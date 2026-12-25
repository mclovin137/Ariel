package br.ariel.contratacao.dominio;

import br.ariel.tarifacao.dominio.Frete;
import br.ariel.tarifacao.dominio.ItemFrete;
import br.ariel.tarifacao.dominio.Transportadora;
import java.util.List;

/** {@code tabelaId} nulo indica preço de API externa, que não pode ser recalculado aqui. */
public record Proposta(Transportadora transportadora, Long tabelaId, Integer versaoTabela, List<ItemFrete> itens,
                       long totalCentavos, int prazoDiasUteis) {

    public static Proposta deTabela(Transportadora transportadora, Frete f) {
        return new Proposta(transportadora, f.tabelaId(), f.versaoTabela(), f.itens(), f.totalCentavos(), f.prazoDiasUteis());
    }
}
