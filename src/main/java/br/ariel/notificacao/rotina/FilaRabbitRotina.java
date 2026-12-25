package br.ariel.notificacao.rotina;

import br.ariel.notificacao.actor.EntregarAvisoActor;
import br.ariel.notificacao.integracao.FilaRabbit;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Consumidor da fila. As tentativas ficam na tabela de envios. */
@Component
@ConditionalOnProperty(name = "ariel.fila", havingValue = "rabbit")
class FilaRabbitRotina {

    private final EntregarAvisoActor entregar;

    FilaRabbitRotina(EntregarAvisoActor entregar) {
        this.entregar = entregar;
    }

    @RabbitListener(queues = FilaRabbit.FILA, concurrency = "16")
    void consumir(String envioId) {
        entregar.executar(UUID.fromString(envioId));
    }
}
