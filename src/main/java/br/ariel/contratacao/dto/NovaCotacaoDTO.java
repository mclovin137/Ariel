package br.ariel.contratacao.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;

/** {@code clienteId} só vale para operador; {@code pesos} nulo usa os pesos padrão. */
public record NovaCotacaoDTO(Long clienteId, @NotNull String ufOrigem, @NotNull String ufDestino, @Max(1_000_000) long pesoKg,
                             @Max(10_000_000) long cubagemDm3, @Max(1_000_000_000_000L) long valorNotaCentavos,
                             PesosDTO pesos) {
}
