package br.ariel.contratacao.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A primeira opção é a recomendada. */
public record CotacaoDTO(UUID id, long clienteId, RotaDTO rota, CargaDTO carga, List<OpcaoDTO> opcoes, List<String> semResposta,
                         int versaoRegra, Instant criadaEm) {

    public record RotaDTO(String ufOrigem, String ufDestino) {
    }

    public record CargaDTO(long pesoRealKg, long cubagemDm3, long valorNotaCentavos) {
    }

    public record ItemDTO(String nome, long centavos) {
    }

    /** {@code tabelaId} nulo indica preço de API externa; {@code desempenhoBp} nulo, transportadora sem histórico. */
    public record OpcaoDTO(long transportadoraId, String transportadora, Long tabelaId, Integer versaoTabela,
                           List<ItemDTO> itens, long totalCentavos, int prazoDiasUteis, Integer desempenhoBp, int nota) {
    }
}
