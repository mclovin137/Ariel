package br.ariel.tarifacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NovaTransportadoraDTO(@NotBlank @Pattern(regexp = "[0-9A-Z]{12}[0-9]{2}") String cnpj,
                                    @NotBlank @Size(max = 60) String nome) {
}
