package br.ariel.notificacao.integracao;

import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.Envio;
import java.io.IOException;

/** Leva o aviso ao cliente por um canal. */
public interface ICarteiro {

    Canal canal();

    /** Lança exceção se o destino não confirmou o recebimento. */
    void entregar(Envio envio) throws IOException, InterruptedException;
}
