package br.ariel.notificacao.integracao;

import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.Envio;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.stereotype.Component;

@Component
class CarteiroWebhook implements ICarteiro {

    private static final Duration PRAZO = Duration.ofSeconds(5);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(PRAZO)
            .followRedirects(HttpClient.Redirect.NEVER).build();

    @Override
    public Canal canal() {
        return Canal.WEBHOOK;
    }

    @Override
    public void entregar(Envio envio) throws IOException, InterruptedException {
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
