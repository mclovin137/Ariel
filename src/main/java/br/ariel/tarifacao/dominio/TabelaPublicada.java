package br.ariel.tarifacao.dominio;

import java.time.LocalDate;

public record TabelaPublicada(long tabelaId, long transportadoraId, Rota rota, int versao, LocalDate inicio) {
}
