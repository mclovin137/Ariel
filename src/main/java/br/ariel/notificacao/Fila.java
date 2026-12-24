package br.ariel.notificacao;

import java.util.UUID;

/** Leva o aviso até o {@link Entregador}. Trocar de fila não muda o resto do módulo. */
interface Fila {

    /** Volta só depois que a fila assumiu o aviso; lança exceção se não conseguiu. */
    void publicar(UUID envioId);
}
