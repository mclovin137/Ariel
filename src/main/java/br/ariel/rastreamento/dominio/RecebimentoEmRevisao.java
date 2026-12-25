package br.ariel.rastreamento.dominio;

public record RecebimentoEmRevisao(long id, String canal, long transportadoraId, String motivo, String conteudo) {
}
