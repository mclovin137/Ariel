package br.ariel.contratacao.dominio;

import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.ItemFrete;
import br.ariel.tarifacao.dominio.Rota;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Tudo o que é preciso para refazer a conta depois: carga, tabela usada, itens e versão da regra. */
public record Cotacao(UUID id, long clienteId, Rota rota, Carga carga, List<Opcao> opcoes, List<String> semResposta,
                      int versaoRegra, Instant criadaEm) {

    /** Uma transportadora no ranking. Vem ordenada: a primeira é a recomendada. */
    public record Opcao(long transportadoraId, String transportadora, Long tabelaId, Integer versaoTabela,
                        List<ItemFrete> itens, long totalCentavos, int prazoDiasUteis, Integer desempenhoBp, int nota) {
    }
}
