package br.ariel.rastreamento;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ariel.Cenario;
import br.ariel.Sessoes;
import br.ariel.TesteIntegrado;
import br.ariel.contratacao.dominio.ChaveCte;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.contratacao.dto.EmbarqueDTO;
import br.ariel.rastreamento.integracao.AssinaturaWebhook;
import br.ariel.rastreamento.integracao.SegredosWebhook;
import br.ariel.tarifacao.dominio.Rota;
import com.jayway.jsonpath.JsonPath;
import java.time.YearMonth;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TesteIntegrado
class RastreamentoTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-32-bytes";
    /** A mesma transportadora de teste para todos os ids. */
    private static final Rota ROTA = new Rota("AM", "RR");

    @TestBean
    private SegredosWebhook segredos;
    @Autowired
    private MockMvc http;
    @Autowired
    private Cenario cenario;
    @Autowired
    private JdbcClient jdbc;

    private NotaFiscal nota;
    private EmbarqueDTO embarque;
    private long cliente;

    static SegredosWebhook segredos() {
        var mapa = new java.util.HashMap<Long, String>();
        for (long id = 1; id < 100; id++) {
            mapa.put(id, SEGREDO);
        }
        return new SegredosWebhook(mapa);
    }

    @BeforeEach
    void contratar() {
        cenario.transportadora("Rastreio", ROTA, 50, 5);
        cliente = cenario.cliente("Loja");
        nota = cenario.nota(cliente);
        embarque = cenario.embarque(cliente, ROTA, nota);
    }

    @Test
    void mesmoFatoPelosDoisCanaisApareceUmaVez() throws Exception {
        webhook(5, "2026-12-24T14:30:47").andExpect(status().isAccepted());
        webhook(5, "2026-12-24T14:30:12").andExpect(status().isOk());
        ocoren("05", "241220261430").andExpect(jsonPath("$.repetidas").value(1)).andExpect(jsonPath("$.aceitas").value(0));

        linhaDoTempo(cliente).andExpect(jsonPath("$.ocorrencias.length()").value(1))
                .andExpect(jsonPath("$.situacao.estado").value("ENTREGUE"))
                .andExpect(jsonPath("$.ocorrencias[0].canal").value("WEBHOOK"));
    }

    @Test
    void fatoAntigoApareceComoForaDeOrdemENaoRecuaOEstado() throws Exception {
        webhook(4, "2026-12-24T14:30:00").andExpect(status().isAccepted());
        ocoren("00", "231220260800").andExpect(jsonPath("$.aceitas").value(1));
        linhaDoTempo(cliente).andExpect(jsonPath("$.situacao.estado").value("SAIU_PARA_ENTREGA"))
                .andExpect(jsonPath("$.ocorrencias[0].fato").value("COLETADO"))
                .andExpect(jsonPath("$.ocorrencias[0].foraDeOrdem").value(true))
                .andExpect(jsonPath("$.ocorrencias[1].foraDeOrdem").value(false));
    }

    @Test
    void assinaturaErradaDa401SemGravarNada() throws Exception {
        long antes = recebimentos();
        String corpo = corpo(embarque.chaveCte(), 5, "2026-12-24T14:30:00");
        http.perform(post("/api/v1/webhooks/ocorrencias/{t}", embarque.transportadoraId()).content(corpo)
                .header("X-Assinatura", "00")).andExpect(status().isUnauthorized());
        http.perform(post("/api/v1/webhooks/ocorrencias/{t}", embarque.transportadoraId()).content(corpo))
                .andExpect(status().isUnauthorized());
        http.perform(post("/api/v1/webhooks/ocorrencias/{t}", 999_999).content(corpo).header("X-Assinatura", assinar(corpo)))
                .andExpect(status().isUnauthorized());
        assertEquals(antes, recebimentos());
    }

    @Test
    void nadaSePerdeMesmoDesconhecidoOuMalFormado() throws Exception {
        enviar(corpo(ChaveCte.gerar(52, YearMonth.of(2026, 12), "12345678000195", 1, 1, 1).valor(), 5, "2026-12-24T14:30:00")).andExpect(status().isAccepted());
        webhook(77, "2026-12-24T15:00:00").andExpect(status().isAccepted());
        enviar("{\"chaveCte\": ").andExpect(status().isBadRequest());
        enviar(corpo("1".repeat(44), 5, "2026-12-24T14:30:00")).andExpect(status().isBadRequest());
        enviar(corpo(embarque.chaveCte().substring(0, 43) + "\\u0000", 5, "2026-12-24T14:30:00")).andExpect(status().isBadRequest());
        enviar(corpo(embarque.chaveCte(), 5, "+999999999-12-24T14:30:00")).andExpect(status().isBadRequest());
        enviar("{\"codigo\": 1}").andExpect(status().isBadRequest());
        enviar("x".repeat(20_000)).andExpect(status().is(413));
        http.perform(get("/api/v1/ocorrencias/revisao").with(Sessoes.operador()))
                .andExpect(jsonPath("$.itens[?(@.motivo == 'código de ocorrência desconhecido: 77')]").exists())
                .andExpect(jsonPath("$.itens[?(@.motivo == 'embarque não encontrado para esta transportadora')]").exists())
                .andExpect(jsonPath("$.itens[?(@.motivo == 'mensagem fora do formato')]").exists());
        http.perform(get("/api/v1/ocorrencias/revisao").with(Sessoes.cliente(cliente))).andExpect(status().isForbidden());
        linhaDoTempo(cliente).andExpect(jsonPath("$.situacao.emRevisao").value(true));
    }

    @Test
    void transportadoraNaoMexeEmEmbarqueDeOutra() throws Exception {
        long outra = cenario.transportadora("Outra", new Rota("AC", "RO"), 50, 5);
        String corpo = corpo(embarque.chaveCte(), 5, "2026-12-24T14:30:00");
        http.perform(post("/api/v1/webhooks/ocorrencias/{t}", outra).content(corpo).header("X-Assinatura", assinar(corpo)))
                .andExpect(status().isAccepted());
        linhaDoTempo(cliente).andExpect(jsonPath("$.ocorrencias.length()").value(0));
    }

    @Test
    void linhaDoTempoLongaMantemOFatoMaisRecente() throws Exception {
        webhook(5, "2026-12-24T14:30:00").andExpect(status().isAccepted());
        jdbc.sql("""
                insert into rastreamento.ocorrencia (embarque_id, chave_cte, codigo, em, descricao, recebimento_id, fora_de_ordem)
                select embarque_id, chave_cte, 1, em - n * interval '1 minute', '', recebimento_id, true
                  from rastreamento.ocorrencia, generate_series(1, 600) n where embarque_id = ?""").param(embarque.id()).update();
        linhaDoTempo(cliente).andExpect(jsonPath("$.ocorrencias.length()").value(200))
                .andExpect(jsonPath("$.ocorrencias[199].fato").value("ENTREGUE"));

        // O que ficou fora da primeira página continua alcançável, sem repetir nem pular.
        var momentos = new java.util.HashSet<String>();
        int lidos = 0;
        String cursor = null;
        do {
            String corpo = pagina(cursor, 200);
            var datas = JsonPath.<java.util.List<String>>read(corpo, "$.ocorrencias[*].em");
            momentos.addAll(datas);
            lidos += datas.size();
            cursor = JsonPath.read(corpo, "$.proximo");
        } while (cursor != null);
        assertEquals(601, lidos);
        assertEquals(601, momentos.size());
    }

    @Test
    void defeitoNossoNoWebhookPedeNovaTentativa() throws Exception {
        jdbc.sql("alter table rastreamento.ocorrencia add constraint defeito check (codigo <> 6) not valid").update();
        try {
            webhook(6, "2026-12-24T14:30:00").andExpect(status().isInternalServerError());
        } finally {
            jdbc.sql("alter table rastreamento.ocorrencia drop constraint defeito").update();
        }
        webhook(6, "2026-12-24T14:30:00").andExpect(status().isAccepted());
    }

    @Test
    void outroClienteNaoVeALinhaDoTempo() throws Exception {
        linhaDoTempo(cenario.cliente("Curioso")).andExpect(status().isNotFound());
        http.perform(multipart("/api/v1/transportadoras/{t}/ocoren", 1).file(new MockMultipartFile("arquivo", new byte[0]))
                .with(Sessoes.cliente(cliente)).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void ocorenRelataNotaDesconhecidaELinhaRuim() throws Exception {
        String arquivo = "000CABECALHO\n" + registro("99999999", "05", "241220261430") + "\n342curta\n";
        importar(arquivo).andExpect(jsonPath("$.emRevisao").value(1)).andExpect(jsonPath("$.erros.length()").value(2));
    }

    @Test
    void vintePedidosIguaisAoMesmoTempoGravamUmFato() throws Exception {
        String corpo = corpo(embarque.chaveCte(), 0, "2026-12-24T08:00:00");
        try (var executor = Executors.newFixedThreadPool(20)) {
            var respostas = java.util.stream.IntStream.range(0, 20).mapToObj(i -> executor.submit(
                    () -> enviar(corpo).andReturn().getResponse().getStatus())).toList();
            int novas = 0;
            for (var r : respostas) {
                novas += r.get() == 202 ? 1 : 0;
            }
            assertEquals(1, novas);
        }
        linhaDoTempo(cliente).andExpect(jsonPath("$.ocorrencias.length()").value(1));
    }

    @Test
    void linhaDoTempoVoltaNoTempoPorPaginas() throws Exception {
        for (int hora = 1; hora <= 3; hora++) {
            webhook(1, "2026-12-24T0" + hora + ":00:00").andExpect(status().isAccepted());
        }
        String recente = pagina(null, 2);
        assertEquals(java.util.List.of("2026-12-24T02:00:00", "2026-12-24T03:00:00"), JsonPath.read(recente, "$.ocorrencias[*].em"));
        String antiga = pagina(JsonPath.read(recente, "$.proximo"), 2);
        assertEquals(java.util.List.of("2026-12-24T01:00:00"), JsonPath.read(antiga, "$.ocorrencias[*].em"));
        assertNull(JsonPath.<String>read(antiga, "$.proximo"));
    }

    private String pagina(String cursor, int limite) throws Exception {
        var pedido = get("/api/v1/embarques/{id}/linha-do-tempo", embarque.id()).param("limite", "" + limite)
                .with(Sessoes.cliente(cliente));
        return http.perform(cursor == null ? pedido : pedido.param("cursor", cursor)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void contratarIniciaOAcompanhamento() {
        await().untilAsserted(() -> linhaDoTempo(cliente)
                .andExpect(jsonPath("$.situacao.estado").value("CTE_AUTORIZADO")));
    }

    @Test
    void segredoCurtoImpedeASubida() {
        assertThrows(IllegalArgumentException.class, () -> new SegredosWebhook(Map.of(1L, "curto")));
        assertEquals(false, new SegredosWebhook(null).confere(1, new byte[0], "00"));
    }

    private long recebimentos() {
        return jdbc.sql("select count(*) from rastreamento.recebimento").query(Long.class).single();
    }

    private ResultActions linhaDoTempo(long clienteId) throws Exception {
        return http.perform(get("/api/v1/embarques/{id}/linha-do-tempo", embarque.id()).with(Sessoes.cliente(clienteId)));
    }

    private ResultActions webhook(int codigo, String dataHora) throws Exception {
        return enviar(corpo(embarque.chaveCte(), codigo, dataHora));
    }

    private ResultActions enviar(String corpo) throws Exception {
        return http.perform(post("/api/v1/webhooks/ocorrencias/{t}", embarque.transportadoraId()).content(corpo)
                .header("X-Assinatura", assinar(corpo)));
    }

    private static String corpo(String chave, int codigo, String dataHora) {
        return "{\"chaveCte\": \"%s\", \"codigo\": %d, \"dataHora\": \"%s\", \"descricao\": \"teste\"}"
                .formatted(chave, codigo, dataHora);
    }

    private static String assinar(String corpo) {
        return HexFormat.of().formatHex(AssinaturaWebhook.calcular(SEGREDO.getBytes(UTF_8), corpo.getBytes(UTF_8)));
    }

    private ResultActions ocoren(String codigo, String data) throws Exception {
        return importar(registro("%08d".formatted(nota.numero()), codigo, data));
    }

    private String registro(String numero, String codigo, String data) {
        return "342" + nota.cnpjEmissor() + "001" + numero + codigo + data + "DESCRICAO";
    }

    private ResultActions importar(String conteudo) throws Exception {
        return http.perform(multipart("/api/v1/transportadoras/{t}/ocoren", embarque.transportadoraId())
                .file(new MockMultipartFile("arquivo", conteudo.getBytes(UTF_8)))
                .with(Sessoes.operador()).with(csrf())).andExpect(status().isOk());
    }
}
