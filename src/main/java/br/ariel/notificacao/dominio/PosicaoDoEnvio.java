package br.ariel.notificacao.dominio;

import java.time.DateTimeException;
import java.time.Instant;
import java.util.UUID;

/** Onde um aviso está na lista dos mais recentes. O texto dela é o cursor da listagem. */
public record PosicaoDoEnvio(Instant atualizadoEm, UUID id) {

    private static final String SEPARADOR = "_";

    /** Nulo pede a primeira página. */
    public static PosicaoDoEnvio ler(String cursor) {
        if (cursor == null) {
            return null;
        }
        var partes = cursor.split(SEPARADOR, 2);
        try {
            return new PosicaoDoEnvio(Instant.parse(partes[0]), UUID.fromString(partes[partes.length - 1]));
        } catch (DateTimeException | IllegalArgumentException e) {
            throw new IllegalArgumentException("cursor inválido", e);
        }
    }

    @Override
    public String toString() {
        return atualizadoEm + SEPARADOR + id;
    }
}
