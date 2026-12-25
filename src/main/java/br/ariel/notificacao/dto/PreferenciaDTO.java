package br.ariel.notificacao.dto;

import br.ariel.notificacao.dominio.Canal;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PreferenciaDTO(@NotNull CodigoOcorrencia fato, @NotNull Canal canal, @NotBlank String destino) {
}
