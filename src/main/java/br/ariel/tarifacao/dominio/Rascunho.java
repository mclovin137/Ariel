package br.ariel.tarifacao.dominio;

import java.time.LocalDate;

public record Rascunho(long id, long transportadoraId, Rota rota, int versao, LocalDate inicio) {
}
