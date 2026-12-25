package br.ariel.contratacao.dto;

/** Preço gravado e o recalculado hoje com a mesma tabela. Nulo quando veio de API externa e não dá para refazer aqui. */
public record ConferenciaDTO(long transportadoraId, long gravadoCentavos, Long recalculadoCentavos) {
}
