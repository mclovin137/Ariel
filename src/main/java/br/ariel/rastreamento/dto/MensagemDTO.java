package br.ariel.rastreamento.dto;

import java.time.LocalDateTime;

/** Corpo do webhook da transportadora. */
public record MensagemDTO(String chaveCte, Integer codigo, LocalDateTime dataHora, String descricao) {
}
