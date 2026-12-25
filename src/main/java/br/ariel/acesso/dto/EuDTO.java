package br.ariel.acesso.dto;

import br.ariel.acesso.dominio.Papel;

public record EuDTO(String email, Papel papel, Long clienteId) {
}
