package br.ariel.notificacao;

import br.ariel.notificacao.actor.EntregarAvisoActor;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Plano B sem broker: a própria tabela é a fila e a entrega acontece neste processo. */
@Component
@ConditionalOnProperty(name = "ariel.fila", havingValue = "banco")
class FilaBanco implements Fila, AutoCloseable {

    private final EntregarAvisoActor entregador;
    private final ExecutorService executor = Executors.newFixedThreadPool(16);

    FilaBanco(EntregarAvisoActor entregador) {
        this.entregador = entregador;
    }

    @Override
    public void publicar(UUID envioId) {
        executor.execute(() -> entregador.executar(envioId));
    }

    @Override
    public void close() {
        executor.close();
    }
}
