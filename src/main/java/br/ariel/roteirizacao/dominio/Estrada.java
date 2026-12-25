package br.ariel.roteirizacao.dominio;

/** Ligação de mão dupla entre duas cidades. */
public record Estrada(String de, String para, long metros, long segundos, long pedagioCentavos) {

    public Estrada {
        if (metros <= 0 || segundos <= 0 || pedagioCentavos < 0) {
            throw new IllegalArgumentException("estrada " + de + "-" + para + " com valores inválidos");
        }
    }
}
