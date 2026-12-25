package br.ariel.tarifacao.dominio;

import java.time.LocalDate;

public record ResumoDaTabela(long id, String transportadora, String ufOrigem, String ufDestino, int versao, LocalDate inicio,
                             LocalDate fim, boolean publicada) {
}
