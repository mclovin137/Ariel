package br.ariel.notificacao;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Entrega um aviso. Pode repetir em caso de queda no meio; o webhook leva o id do envio para o cliente descartar. */
@Component
class Entregador {

    private static final Logger LOG = LoggerFactory.getLogger(Entregador.class);
    private static final Duration PRAZO = Duration.ofSeconds(5);

    private final Envios envios;
    private final ValidadorDestino destinos;
    private final JavaMailSender correio;
    private final String remetente;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(PRAZO)
            .followRedirects(HttpClient.Redirect.NEVER).build();

    Entregador(Envios envios, ValidadorDestino destinos, JavaMailSender correio,
               @Value("${ariel.notificacao.remetente:ariel@ariel.test}") String remetente) {
        this.envios = envios;
        this.destinos = destinos;
        this.correio = correio;
        this.remetente = remetente;
    }

    void entregar(UUID id) {
        var envio = envios.porId(id).filter(e -> !e.concluido()).orElse(null);
        if (envio == null) {
            return;
        }
        try {
            destinos.exigirValido(envio.canal(), envio.destino());
            switch (envio.canal()) {
                case EMAIL -> enviarEmail(envio);
                case WEBHOOK -> enviarWebhook(envio);
            }
            envios.marcarEnviado(id);
        } catch (IOException | MailException | IllegalArgumentException e) {
            LOG.warn("aviso {} falhou na tentativa {}: {}", id, envio.tentativas() + 1, e.getClass().getSimpleName());
            envios.registrarFalha(id);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();   // continua na fila e sai de novo depois
        }
    }

    private void enviarEmail(Envio envio) {
        var mensagem = new SimpleMailMessage();
        mensagem.setFrom(remetente);
        mensagem.setTo(envio.destino());
        mensagem.setSubject(envio.assunto());
        mensagem.setText(envio.corpo());
        correio.send(mensagem);
    }

    private void enviarWebhook(Envio envio) throws IOException, InterruptedException {
        var requisicao = HttpRequest.newBuilder(URI.create(envio.destino())).timeout(PRAZO)
                .header("Content-Type", "application/json").header("X-Ariel-Envio", envio.id().toString())
                .POST(HttpRequest.BodyPublishers.ofString(envio.corpo())).build();
        // O prazo cobre também o corpo da resposta: um destino que goteja não pode prender a entrega dos outros.
        var pedido = http.sendAsync(requisicao, HttpResponse.BodyHandlers.discarding());
        try {
            int status = pedido.get(PRAZO.toMillis(), TimeUnit.MILLISECONDS).statusCode();
            if (status / 100 != 2) {
                throw new IOException("o destino respondeu " + status);
            }
        } catch (TimeoutException | ExecutionException e) {
            throw new IOException("o destino não respondeu a tempo", e);
        } finally {
            pedido.cancel(true);
        }
    }
}
