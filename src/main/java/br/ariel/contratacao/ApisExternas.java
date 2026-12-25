package br.ariel.contratacao;

import br.ariel.tarifacao.actor.BuscarTransportadoraActor;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Transportadoras que cotam por API, configuradas em {@code ariel.apis-externas.<id da transportadora>}. */
@Component
@EnableConfigurationProperties(ApisExternas.Enderecos.class)
class ApisExternas {

    @ConfigurationProperties("ariel")
    record Enderecos(Map<Long, URI> apisExternas) {

        Enderecos {
            apisExternas = apisExternas == null ? Map.of() : Map.copyOf(apisExternas);
        }
    }

    private final Enderecos enderecos;
    private final BuscarTransportadoraActor transportadoras;
    private final JsonMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build();

    ApisExternas(Enderecos enderecos, BuscarTransportadoraActor transportadoras, JsonMapper json) {
        this.enderecos = enderecos;
        this.transportadoras = transportadoras;
        this.json = json;
    }

    List<FonteDeOfertas> fontes() {
        return enderecos.apisExternas().entrySet().stream()
                .flatMap(e -> transportadoras.executar(e.getKey()).stream()
                        .map(t -> (FonteDeOfertas) new ApiTransportadora(t, e.getValue(), http, json)))
                .toList();
    }
}
