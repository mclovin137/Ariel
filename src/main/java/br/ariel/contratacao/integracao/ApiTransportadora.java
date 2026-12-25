package br.ariel.contratacao.integracao;

import br.ariel.contratacao.dominio.PedidoDeOferta;
import br.ariel.contratacao.dominio.Proposta;
import br.ariel.tarifacao.dominio.ItemFrete;
import br.ariel.tarifacao.dominio.Transportadora;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import tools.jackson.databind.json.JsonMapper;

/** Camada anticorrupção da API de uma transportadora: traduz o contrato dela para o do Ariel. */
class ApiTransportadora implements IFonteDeOfertas {

    record Requisicao(String ufOrigem, String ufDestino, long pesoKg, long cubagemDm3, long valorNotaCentavos) {
    }

    record Resposta(long totalCentavos, int prazoDiasUteis) {
    }

    private static final Duration PRAZO = Duration.ofMillis(800);

    private final Transportadora transportadora;
    private final URI endereco;
    private final HttpClient http;
    private final JsonMapper json;

    ApiTransportadora(Transportadora transportadora, URI endereco, HttpClient http, JsonMapper json) {
        this.transportadora = transportadora;
        this.endereco = endereco;
        this.http = http;
        this.json = json;
    }

    @Override
    public String nome() {
        return transportadora.nome();
    }

    @Override
    public Duration prazo() {
        return PRAZO;
    }

    @Override
    public List<Proposta> consultar(PedidoDeOferta p) throws Exception {
        var corpo = json.writeValueAsString(new Requisicao(p.rota().ufOrigem(), p.rota().ufDestino(),
                p.carga().pesoRealKg(), p.carga().cubagemDm3(), p.carga().valorNotaCentavos()));
        var requisicao = HttpRequest.newBuilder(endereco).timeout(PRAZO).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build();
        var resposta = http.send(requisicao, HttpResponse.BodyHandlers.ofString());
        if (resposta.statusCode() != 200) {
            throw new IllegalStateException("a transportadora respondeu " + resposta.statusCode());
        }
        var r = json.readValue(resposta.body(), Resposta.class);
        if (r.totalCentavos() <= 0 || r.prazoDiasUteis() <= 0) {
            throw new IllegalStateException("a transportadora respondeu um preço inválido");
        }
        return List.of(new Proposta(transportadora, null, null,
                List.of(new ItemFrete("frete informado pela transportadora", r.totalCentavos())), r.totalCentavos(),
                r.prazoDiasUteis()));
    }
}
