package br.ariel.comum.dominio;

/** Quantos itens cabem numa página. */
public record Limite(int itens) {

    public static final int MAXIMO = 200;
    private static final int PADRAO = 50;

    public Limite {
        if (itens < 1 || itens > MAXIMO) {
            throw new IllegalArgumentException("o limite vai de 1 a " + MAXIMO);
        }
    }

    public static Limite de(Integer informado) {
        return new Limite(informado == null ? PADRAO : informado);
    }

    /** Um item a mais que a página: se ele vier, existe a próxima. */
    public int comSobra() {
        return itens + 1;
    }
}
