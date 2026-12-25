package br.ariel.notificacao;

import br.ariel.notificacao.actor.EntregarAvisoActor;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** RabbitMQ com confirmação de publicação. As tentativas ficam na tabela de envios; o que o consumidor rejeita vai para a DLQ. */
@Configuration
@ConditionalOnProperty(name = "ariel.fila", havingValue = "rabbit")
class FilaRabbit implements Fila {

    static final String FILA = "ariel.notificacoes";
    static final String MORTAS = "ariel.notificacoes.mortas";
    private static final int ESPERA_CONFIRMACAO_S = 5;

    private final RabbitTemplate rabbit;
    private final EntregarAvisoActor entregador;

    FilaRabbit(RabbitTemplate rabbit, EntregarAvisoActor entregador) {
        this.rabbit = rabbit;
        this.entregador = entregador;
    }

    @Bean
    static Queue notificacoes() {
        return QueueBuilder.durable(FILA).deadLetterExchange("").deadLetterRoutingKey(MORTAS).build();
    }

    @Bean
    static Queue notificacoesMortas() {
        return QueueBuilder.durable(MORTAS).build();
    }

    @Override
    public void publicar(UUID envioId) {
        var confirmacao = new CorrelationData(envioId.toString());
        rabbit.convertAndSend("", FILA, envioId.toString(), confirmacao);
        try {
            if (!confirmacao.getFuture().get(ESPERA_CONFIRMACAO_S, TimeUnit.SECONDS).ack()) {
                throw new IllegalStateException("o broker recusou o aviso");
            }
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("o broker não confirmou o aviso", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("publicação interrompida", e);
        }
    }

    @RabbitListener(queues = FILA, concurrency = "16")
    void consumir(String envioId) {
        entregador.executar(UUID.fromString(envioId));
    }
}
