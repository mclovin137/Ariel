package br.ariel.tarifacao.dominio;

/** Condições comerciais de uma tabela nova. */
public record Condicoes(long freteMinimoCentavos, int adValoremBp, int grisBp, long pedagio100kgCentavos, long tdeCentavos,
                        int prazoDiasUteis) {
}
