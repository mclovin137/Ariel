package br.ariel.notificacao.integracao;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class FilaRabbitTest {

    @Test
    void soConsideraPublicadoOQueOBrokerConfirmou() {
        assertDoesNotThrow(() -> fila(c -> c.getFuture().complete(new CorrelationData.Confirm(true, null)))
                .publicar(UUID.randomUUID()));
        assertThrows(IllegalStateException.class,
                () -> fila(c -> c.getFuture().complete(new CorrelationData.Confirm(false, "cheio"))).publicar(UUID.randomUUID()));
        assertThrows(IllegalStateException.class,
                () -> fila(c -> c.getFuture().completeExceptionally(new IllegalStateException())).publicar(UUID.randomUUID()));
    }

    @Test
    void interrupcaoViraFalhaEMantemOSinal() {
        assertThrows(IllegalStateException.class,
                () -> fila(c -> Thread.currentThread().interrupt()).publicar(UUID.randomUUID()));
        assertTrue(Thread.interrupted());
    }

    private static FilaRabbit fila(Consumer<CorrelationData> broker) {
        var rabbit = mock(RabbitTemplate.class);
        doAnswer(chamada -> {
            broker.accept(chamada.getArgument(3));
            return null;
        }).when(rabbit).convertAndSend(anyString(), anyString(), any(Object.class), any(CorrelationData.class));
        return new FilaRabbit(rabbit);
    }
}
