package br.ariel.roteirizacao.dto;

import java.util.List;

public record TrechoDTO(List<CidadeDTO> cidades, long metros, long segundos, long pedagioCentavos, int expandidas) {
}
