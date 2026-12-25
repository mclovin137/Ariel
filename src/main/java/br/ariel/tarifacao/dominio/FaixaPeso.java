package br.ariel.tarifacao.dominio;

/** Faixa [deKg, ateKg). {@code ateKg} nulo significa sem limite superior. */
public record FaixaPeso(long deKg, Long ateKg, long valorKgCentavos) {

    public FaixaPeso {
        if (deKg < 0) {
            throw new IllegalArgumentException("início da faixa não pode ser negativo");
        }
        if (ateKg != null && ateKg <= deKg) {
            throw new IllegalArgumentException("fim da faixa deve ser maior que o início: " + deKg + " a " + ateKg);
        }
        if (valorKgCentavos <= 0) {
            throw new IllegalArgumentException("valor por kg deve ser maior que zero");
        }
    }

    public boolean contem(long pesoKg) {
        return pesoKg >= deKg && (ateKg == null || pesoKg < ateKg);
    }
}
