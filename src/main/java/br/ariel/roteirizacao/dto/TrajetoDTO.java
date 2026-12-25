package br.ariel.roteirizacao.dto;

import java.util.List;

public record TrajetoDTO(long metros, long segundos, List<double[]> pontos) {
}
