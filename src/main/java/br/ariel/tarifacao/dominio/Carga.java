package br.ariel.tarifacao.dominio;

/** Carga a cotar. Só inteiros: quilos, decímetros cúbicos e centavos. */
public record Carga(long pesoRealKg, long cubagemDm3, long valorNotaCentavos) {

    /** Fator rodoviário: 300 kg por metro cúbico. */
    private static final long KG_POR_M3 = 300;
    private static final long DM3_POR_M3 = 1_000;

    public Carga {
        if (pesoRealKg <= 0) {
            throw new IllegalArgumentException("peso real deve ser maior que zero");
        }
        if (cubagemDm3 < 0 || valorNotaCentavos < 0) {
            throw new IllegalArgumentException("cubagem e valor da nota não podem ser negativos");
        }
    }

    /** Peso cubado, arredondado para cima no quilo. */
    public long pesoCubadoKg() {
        return Math.ceilDiv(Math.multiplyExact(cubagemDm3, KG_POR_M3), DM3_POR_M3);
    }

    /** O maior entre o peso real e o cubado. */
    public long pesoTaxadoKg() {
        return Math.max(pesoRealKg, pesoCubadoKg());
    }
}
