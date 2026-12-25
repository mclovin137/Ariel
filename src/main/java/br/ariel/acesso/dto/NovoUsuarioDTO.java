package br.ariel.acesso.dto;

import br.ariel.acesso.dominio.Papel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NovoUsuarioDTO(@NotBlank @Email String email, @NotBlank String senha, @NotNull Papel papel, Long clienteId) {

    @Override
    public String toString() {
        return "NovoUsuarioDTO[papel=" + papel + "]";
    }
}
