package br.ariel.tarifacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record NovaTabelaDTO(@NotNull Long transportadoraId, @NotBlank String ufOrigem, @NotBlank String ufDestino,
                            @NotNull LocalDate inicio, @NotNull CondicoesDTO condicoes,
                            @NotBlank @Size(max = 100_000) String faixasCsv) {

    /** Valores em centavos, percentuais em pontos-base. */
    public record CondicoesDTO(long freteMinimoCentavos, int adValoremBp, int grisBp, long pedagio100kgCentavos,
                               long tdeCentavos, int prazoDiasUteis) {
    }
}
