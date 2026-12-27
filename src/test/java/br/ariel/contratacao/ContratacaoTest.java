package br.ariel.contratacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ariel.Cenario;
import br.ariel.Sessoes;
import br.ariel.TesteIntegrado;
import br.ariel.contratacao.actor.ConferirCotacaoActor;
import br.ariel.contratacao.actor.ConsultarCotacaoActor;
import br.ariel.contratacao.actor.CotarActor;
import br.ariel.contratacao.actor.ListarEmbarquesActor;
import br.ariel.contratacao.actor.RegistrarDesfechoActor;
import br.ariel.contratacao.dominio.DiasUteis;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.contratacao.dto.CotacaoDTO;
import br.ariel.contratacao.dto.EmbarqueDTO;
import br.ariel.contratacao.dto.NovaCotacaoDTO;
import br.ariel.contratacao.dto.PesosDTO;
import br.ariel.tarifacao.actor.CriarRascunhoActor;
import br.ariel.tarifacao.actor.PublicarTabelaActor;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.Condicoes;
import br.ariel.tarifacao.dominio.FaixaPeso;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.Rota;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

@TesteIntegrado
class ContratacaoTest {

    @Autowired
    private CotarActor cotar;
    @Autowired
    private ConsultarCotacaoActor consultar;
    @Autowired
    private ConferirCotacaoActor conferir;
    @Autowired
    private ListarEmbarquesActor listar;
    @Autowired
    private RegistrarDesfechoActor desfecho;
    @Autowired
    private CriarRascunhoActor criarRascunho;
    @Autowired
    private PublicarTabelaActor publicar;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private Cenario cenario;
    @Autowired
    private MockMvc http;

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void cotacaoAntigaERefeitaComOMesmoValorDepoisDeTrocarATabela() {
        var rota = new Rota("BA", "SE");
        long transportadora = cenario.transportadora("Reproduz", rota, 80, 3);
        Cenario.entrarComo(cenario.cliente("Loja"));
        var cotacao = cotar.executar(new NovaCotacaoDTO(null, "BA", "SE", 380, 800, 4_500_000, null));

        long nova = criarRascunho.executar(transportadora, rota, LocalDate.now(Calendario.FUSO).plusDays(1),
                new Condicoes(0, 0, 0, 0, 0, 9), new FaixasPeso(List.of(new FaixaPeso(0, null, 999))));
        publicar.executar(nova);

        var relida = consultar.executar(cotacao.id()).orElseThrow();
        assertEquals(cotacao, relida);
        var conferencia = conferir.executar(cotacao.id()).orElseThrow().getFirst();
        assertEquals(cotacao.opcoes().getFirst().totalCentavos(), conferencia.gravadoCentavos());
        assertEquals(380 * 80 + 13_500 + 6_750 + 1_800, conferencia.recalculadoCentavos());
    }

    @Test
    void contrataPelaApiComCteValidoECnpjAlfanumerico() throws Exception {
        var rota = new Rota("PE", "PB");
        long barata = cenario.transportadora("Barata", rota, 50, 5);
        long cara = cenario.transportadora("Cara", rota, 500, 5);
        long cliente = cenario.cliente("Loja");
        Cenario.entrarComo(cliente);
        var cotacao = cenario.cotar(rota, 100, 100_000);
        SecurityContextHolder.clearContext();
        assertEquals(barata, cotacao.opcoes().getFirst().transportadoraId());

        contratar(cliente, cotacao, cara, null).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("escolher outra transportadora exige justificativa"));
        contratar(cliente, cotacao, cara, "cliente pediu").andExpect(status().isCreated())
                .andExpect(jsonPath("$.justificativa").value("cliente pediu"));
        contratar(cliente, cotacao, cara, "de novo").andExpect(status().isConflict());

        http.perform(get("/api/v1/embarques").with(Sessoes.cliente(cliente))).andExpect(jsonPath("$.itens.length()").value(1));
        Cenario.entrarComo(cliente);
        long id = listar.executar(null, null).itens().getFirst().id();
        SecurityContextHolder.clearContext();
        http.perform(get("/api/v1/embarques/{id}/cte.xml", id).with(Sessoes.cliente(cliente)))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML));
        http.perform(get("/api/v1/embarques/{id}", id).with(Sessoes.operador())).andExpect(status().isOk());
    }

    @Test
    void outroClienteRecebe404() throws Exception {
        var rota = new Rota("RS", "SC");
        cenario.transportadora("Sul", rota, 50, 5);
        long dono = cenario.cliente("Dono");
        long curioso = cenario.cliente("Curioso");
        var embarque = cenario.embarque(dono, rota, cenario.nota(dono));
        for (String caminho : List.of("/api/v1/embarques/" + embarque.id(), "/api/v1/embarques/" + embarque.id() + "/cte.xml",
                "/api/v1/cotacoes/" + embarque.cotacaoId(), "/api/v1/cotacoes/" + embarque.cotacaoId() + "/conferencia")) {
            http.perform(get(caminho).with(Sessoes.cliente(curioso))).andExpect(status().isNotFound());
            http.perform(get(caminho).with(Sessoes.cliente(dono))).andExpect(status().isOk());
        }
        http.perform(get("/api/v1/embarques").with(Sessoes.cliente(curioso))).andExpect(jsonPath("$.itens.length()").value(0));
    }

    @Test
    void buscaPorCteEPorNotaSoNoProprioCliente() throws Exception {
        var rota = new Rota("ES", "RJ");
        cenario.transportadora("Busca", rota, 50, 5);
        long dono = cenario.cliente("Dono");
        long curioso = cenario.cliente("Curioso");
        var nota = cenario.nota(dono);
        var embarque = cenario.embarque(dono, rota, nota);
        for (var filtro : java.util.Map.of("chaveCte", embarque.chaveCte(), "nota", "" + nota.numero()).entrySet()) {
            var pedido = get("/api/v1/embarques/busca").param(filtro.getKey(), filtro.getValue());
            http.perform(pedido.with(Sessoes.cliente(dono))).andExpect(jsonPath("$.itens[0].id").value(embarque.id()));
        }
        http.perform(get("/api/v1/embarques/busca").param("chaveCte", embarque.chaveCte()).with(Sessoes.cliente(curioso)))
                .andExpect(jsonPath("$.itens.length()").value(0));
        http.perform(get("/api/v1/embarques/busca").param("nota", "" + nota.numero()).with(Sessoes.cliente(curioso)))
                .andExpect(jsonPath("$.itens.length()").value(0));
        http.perform(get("/api/v1/embarques/busca").with(Sessoes.cliente(dono))).andExpect(status().isBadRequest());
    }

    @Test
    void paginaDeEmbarquesSoTrazOsDoCliente() {
        var rota = new Rota("AC", "RO");
        cenario.transportadora("Pagina", rota, 50, 5);
        long dono = cenario.cliente("Dono");
        long outro = cenario.cliente("Outro");
        var doDono = new java.util.ArrayList<Long>();
        for (int i = 0; i < 3; i++) {
            doDono.addFirst(cenario.embarque(dono, rota, cenario.nota(dono)).id());
            cenario.embarque(outro, rota, cenario.nota(outro));
        }
        Cenario.entrarComo(dono);
        var primeira = listar.executar(null, 2);
        var segunda = listar.executar(primeira.proximo(), 2);
        assertEquals(doDono, java.util.stream.Stream.of(primeira, segunda).flatMap(p -> p.itens().stream())
                .map(EmbarqueDTO::id).toList());
        assertEquals(null, segunda.proximo());
        assertThrows(IllegalArgumentException.class, () -> listar.executar("x", null));
    }

    @Test
    void clienteNaoCotaEmNomeDeOutroEOperadorPrecisaInformar() throws Exception {
        long cliente = cenario.cliente("Certo");
        String pedido = """
                {"clienteId": 999999, "ufOrigem": "GO", "ufDestino": "SP", "pesoKg": 10, "cubagemDm3": 0,
                 "valorNotaCentavos": 1000}""";
        http.perform(cotar(pedido).with(Sessoes.cliente(cliente))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value(cliente));
        http.perform(cotar(pedido).with(Sessoes.operador())).andExpect(status().isBadRequest());
        http.perform(cotar(pedido.replace("999999", "null")).with(Sessoes.operador())).andExpect(status().isBadRequest());
        http.perform(cotar(pedido.replace("\"GO\"", "\"XX\"")).with(Sessoes.cliente(cliente)))
                .andExpect(status().isBadRequest());
        http.perform(cotar(pedido.replace("1000}", "9223372036854775807}")).with(Sessoes.cliente(cliente)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pesoInformadoMudaARecomendada() {
        var rota = new Rota("TO", "MA");
        long barata = cenario.transportadora("Barata", rota, 50, 9);
        long rapida = cenario.transportadora("Rapida", rota, 500, 1);
        Cenario.entrarComo(cenario.cliente("Loja"));
        assertEquals(barata, recomendada(new PesosDTO(1, 0, 0)));
        assertEquals(rapida, recomendada(new PesosDTO(0, 1, 0)));
        assertThrows(IllegalArgumentException.class, () -> recomendada(new PesosDTO(0, 0, 1)));
    }

    private long recomendada(PesosDTO pesos) {
        return cotar.executar(new NovaCotacaoDTO(null, "TO", "MA", 100, 0, 0, pesos)).opcoes().getFirst().transportadoraId();
    }

    @Test
    void recusaNotaRepetidaTransportadoraDeForaESemNota() {
        var rota = new Rota("PA", "AP");
        cenario.transportadora("Norte", rota, 50, 5);
        long cliente = cenario.cliente("Loja");
        var nota = cenario.nota(cliente);
        cenario.embarque(cliente, rota, nota);
        assertThrows(IllegalStateException.class, () -> cenario.embarque(cliente, rota, nota));
        Cenario.entrarComo(cliente);
        var cotacao = cenario.cotar(rota, 1, 0);
        assertThrows(IllegalArgumentException.class, () -> cenario.contratar(cotacao, -1, List.of(nota)));
        long certa = cotacao.opcoes().getFirst().transportadoraId();
        assertThrows(IllegalArgumentException.class, () -> cenario.contratar(cotacao, certa, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new NotaFiscal("123", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new NotaFiscal("12345678000195", 1, 0));
    }

    @Test
    void clienteNaoRegistraNotaDeOutro() {
        var rota = new Rota("AL", "SE");
        cenario.transportadora("Nota", rota, 50, 5);
        long dono = cenario.cliente("Dono");
        long curioso = cenario.cliente("Curioso");
        var notaDoDono = cenario.nota(dono);
        assertThrows(IllegalArgumentException.class, () -> cenario.embarque(curioso, rota, notaDoDono));
        assertEquals(dono, cenario.embarque(dono, rota, notaDoDono).clienteId());
    }

    @Test
    void cotacaoVencidaNaoEContratada() {
        var rota = new Rota("PR", "SC");
        cenario.transportadora("Vence", rota, 50, 5);
        long cliente = cenario.cliente("Loja");
        Cenario.entrarComo(cliente);
        var c = cenario.cotar(rota, 1, 0);
        jdbc.sql("update contratacao.cotacao set criada_em = now() - interval '8 days' where id = ?").param(c.id()).update();
        var notas = List.of(cenario.nota(cliente));
        long certa = c.opcoes().getFirst().transportadoraId();
        assertThrows(IllegalStateException.class, () -> cenario.contratar(c, certa, notas));
    }

    @Test
    void desempenhoSoContaComCincoEntregas() {
        var rota = new Rota("CE", "RN");
        cenario.transportadora("Pontual", rota, 50, 5);
        long cliente = cenario.cliente("Loja");
        for (int i = 0; i < 5; i++) {
            Cenario.entrarComo(cliente);
            assertEquals(null, cenario.cotar(rota, 1, 0).opcoes()
                    .getFirst().desempenhoBp());
            desfecho.executar(cenario.embarque(cliente, rota, cenario.nota(cliente)).id(), i > 0);
        }
        Cenario.entrarComo(cliente);
        assertEquals(8_000, cenario.cotar(rota, 1, 0).opcoes()
                .getFirst().desempenhoBp());
    }

    @Test
    void previsaoPulaFimDeSemana() {
        assertEquals(LocalDate.of(2026, 12, 29), DiasUteis.somar(LocalDate.of(2026, 12, 24), 3));
    }

    private org.springframework.test.web.servlet.ResultActions contratar(long cliente, CotacaoDTO cotacao,
            long transportadora, String motivo) throws Exception {
        var nota = cenario.nota(cliente);
        return http.perform(post("/api/v1/embarques").with(Sessoes.cliente(cliente)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"cotacaoId": "%s", "transportadoraId": %d, "justificativa": %s,
                         "notas": [{"cnpjEmissor": "%s", "serie": 1, "numero": %d}]}""".formatted(cotacao.id(),
                        transportadora, motivo == null ? "null" : "\"" + motivo + "\"", nota.cnpjEmissor(), nota.numero())));
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder cotar(String corpo) {
        return post("/api/v1/cotacoes").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo);
    }
}
