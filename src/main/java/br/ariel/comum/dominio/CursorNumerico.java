package br.ariel.comum.dominio;

/** Cursor das listagens que continuam a partir do id do último item visto. */
public final class CursorNumerico {

    private CursorNumerico() {
    }

    /** Nulo pede a primeira página. */
    public static Long ler(String informado) {
        if (informado == null) {
            return null;
        }
        try {
            return Long.valueOf(informado);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("cursor inválido", e);
        }
    }
}
