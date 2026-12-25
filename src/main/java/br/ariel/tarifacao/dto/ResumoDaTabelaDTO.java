package br.ariel.tarifacao.dto;

import java.time.LocalDate;

public record ResumoDaTabelaDTO(long id, String transportadora, String ufOrigem, String ufDestino, int versao,
                                LocalDate inicio, LocalDate fim, boolean publicada) {
}
