package br.ariel.tarifacao;

import br.ariel.tarifacao.dominio.Rota;
import java.time.LocalDate;

public record TabelaPublicada(long tabelaId, long transportadoraId, Rota rota, int versao, LocalDate inicio) {
}
