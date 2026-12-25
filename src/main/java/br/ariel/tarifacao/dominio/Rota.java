package br.ariel.tarifacao.dominio;

import java.util.regex.Pattern;

/** Par de UFs de uma tabela de frete. */
public record Rota(String ufOrigem, String ufDestino) {

    private static final Pattern UF = Pattern.compile("[A-Z]{2}");

    public Rota {
        if (ufOrigem == null || ufDestino == null || !UF.matcher(ufOrigem).matches()
                || !UF.matcher(ufDestino).matches()) {
            throw new IllegalArgumentException("UF deve ter duas letras maiúsculas");
        }
    }
}
