package br.ariel.rastreamento.dto;

public record EmRevisaoDTO(long id, String canal, long transportadoraId, String motivo, String conteudo) {
}
