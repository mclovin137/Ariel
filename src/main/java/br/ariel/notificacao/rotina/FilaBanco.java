package br.ariel.notificacao.rotina;

import br.ariel.notificacao.actor.EntregarAvisoActor;
import br.ariel.notificacao.integracao.IFila;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Plano B sem broker: a própria tabela é a fila e a entrega acontece neste processo. */
@Component
@ConditionalOnProperty(name = "ariel.fila", havingValue = "banco")
class FilaBanco implements IFila, AutoCloseable {

    private final EntregarAvisoActor entregar;
    private final ExecutorService executor = Executors.newFixedThreadPool(16);

    FilaBanco(EntregarAvisoActor entregar) {
        this.entregar = entregar;
    }

    @Override
    public void publicar(UUID envioId) {
        executor.execute(() -> entregar.executar(envioId));
    }

    @Override
    public void close() {
        executor.close();
    }
}
