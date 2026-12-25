package br.ariel.contratacao.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ariel.contratacao.dominio.PedidoDeOferta;
import br.ariel.contratacao.dominio.Proposta;
import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.Transportadora;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ConsultaParalelaTest {

    private static final PedidoDeOferta PEDIDO = new PedidoDeOferta(new Rota("GO", "SP"), new Carga(10, 0, 0), LocalDate.EPOCH);

    private HttpServer servidor;

    @BeforeEach
    void subir() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        responder("/rapida", 200, "{\"totalCentavos\": 5000, \"prazoDiasUteis\": 2}", 0);
        responder("/lenta", 200, "{\"totalCentavos\": 1, \"prazoDiasUteis\": 1}", 5_000);
        responder("/quebrada", 500, "{}", 0);
        responder("/invalida", 200, "{\"totalCentavos\": -1, \"prazoDiasUteis\": 1}", 0);
        servidor.start();
    }

    @AfterEach
    void parar() {
        servidor.stop(0);
    }

    @Test
    void respondeNoPrazoEDizQuemFaltou() {
        long inicio = System.nanoTime();
        var resultado = new ConsultaParalela().consultar(
                List.of(api("lenta"), api("rapida"), api("quebrada"), api("invalida")), PEDIDO);
        var duracao = Duration.ofNanos(System.nanoTime() - inicio);

        assertEquals(List.of(5_000L), resultado.propostas().stream().map(Proposta::totalCentavos).toList());
        assertEquals(List.of("lenta", "quebrada", "invalida"), resultado.semResposta());
        assertTrue(duracao.compareTo(Duration.ofMillis(900)) < 0, "levou " + duracao);
    }

    private IFonteDeOfertas api(String nome) {
        return new ApiTransportadora(new Transportadora(1, "12345678000195", nome),
                URI.create("http://127.0.0.1:" + servidor.getAddress().getPort() + "/" + nome), HttpClient.newHttpClient(),
                JsonMapper.builder().build());
    }

    private void responder(String caminho, int status, String corpo, long esperaMs) {
        servidor.createContext(caminho, troca -> {
            try {
                Thread.sleep(esperaMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            var bytes = corpo.getBytes(StandardCharsets.UTF_8);
            troca.sendResponseHeaders(status, bytes.length);
            troca.getResponseBody().write(bytes);
            troca.close();
        });
    }
}
