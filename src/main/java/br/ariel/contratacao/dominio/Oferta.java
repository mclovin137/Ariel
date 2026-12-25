package br.ariel.contratacao.dominio;

/** Preço e prazo de uma transportadora. {@code desempenhoBp} nulo significa que ela ainda não tem histórico. */
public record Oferta(long transportadoraId, long totalCentavos, int prazoDiasUteis, Integer desempenhoBp) {

    static final int MAXIMO_BP = 10_000;

    public Oferta {
        if (totalCentavos < 0 || prazoDiasUteis <= 0) {
            throw new IllegalArgumentException("total e prazo inválidos");
        }
        if (desempenhoBp != null && (desempenhoBp < 0 || desempenhoBp > MAXIMO_BP)) {
            throw new IllegalArgumentException("desempenho deve ficar entre 0 e " + MAXIMO_BP + " pontos-base");
        }
    }
}
