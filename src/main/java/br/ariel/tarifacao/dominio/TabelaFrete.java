package br.ariel.tarifacao.dominio;

/** Versão de uma tabela de frete. Valores em centavos, percentuais em pontos-base (30 = 0,30%). */
public record TabelaFrete(long id, int versao, FaixasPeso faixas, long freteMinimoCentavos, int adValoremBp,
                          int grisBp, long pedagio100kgCentavos, long tdeCentavos, int prazoDiasUteis) {

    public TabelaFrete {
        if (freteMinimoCentavos < 0 || adValoremBp < 0 || grisBp < 0 || pedagio100kgCentavos < 0 || tdeCentavos < 0) {
            throw new IllegalArgumentException("valores da tabela não podem ser negativos");
        }
        if (prazoDiasUteis <= 0) {
            throw new IllegalArgumentException("prazo deve ser de ao menos um dia útil");
        }
    }
}
