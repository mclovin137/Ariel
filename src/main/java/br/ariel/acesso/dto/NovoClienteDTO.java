package br.ariel.acesso.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NovoClienteDTO(@NotBlank @Pattern(regexp = "[0-9A-Z]{12}[0-9]{2}") String cnpj,
                             @NotBlank @Size(max = 60) String nome) {
}
