package br.ariel.notificacao.integracao;

import java.util.UUID;

/** Leva o aviso até quem entrega. Trocar de fila não muda o resto do módulo. */
public interface IFila {

    /** Volta só depois que a fila assumiu o aviso; lança exceção se não conseguiu. */
    void publicar(UUID envioId);
}
