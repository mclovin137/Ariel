package br.ariel.contratacao;

import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Frete;
import br.ariel.tarifacao.dominio.ItemFrete;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.Transportadora;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

/** De onde vêm preços: as tabelas próprias ou a API de uma transportadora. */
interface FonteDeOfertas {

    record Pedido(Rota rota, Carga carga, LocalDate dia) {
    }

    /** {@code tabelaId} nulo indica preço de API externa, que não pode ser recalculado aqui. */
    record Proposta(Transportadora transportadora, Long tabelaId, Integer versaoTabela, List<ItemFrete> itens,
                    long totalCentavos, int prazoDiasUteis) {

        static Proposta deTabela(Transportadora transportadora, Frete f) {
            return new Proposta(transportadora, f.tabelaId(), f.versaoTabela(), f.itens(), f.totalCentavos(),
                    f.prazoDiasUteis());
        }
    }

    String nome();

    Duration prazo();

    List<Proposta> consultar(Pedido pedido) throws Exception;
}
