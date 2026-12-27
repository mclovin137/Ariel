package br.ariel.notificacao;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ariel.Cenario;
import br.ariel.Sessoes;
import br.ariel.TesteIntegrado;
import br.ariel.contratacao.dto.EmbarqueDTO;
import br.ariel.notificacao.actor.ContarParadosActor;
import br.ariel.notificacao.builder.AvisoBuilder;
import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.PosicaoDoEnvio;
import br.ariel.notificacao.dto.PreferenciaDTO;
import br.ariel.rastreamento.actor.ReceberActor;
import br.ariel.rastreamento.actor.RegistrarOcorrenciaActor;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import br.ariel.rastreamento.dominio.Ocorrencia;
import br.ariel.tarifacao.dominio.Rota;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@TesteIntegrado
class NotificacaoTest {

    private static final Destinos DESTINOS = new Destinos();
    private static final Rota ROTA = new Rota("MA", "PI");
    private static final LocalDateTime EM = LocalDateTime.of(2026, 12, 24, 14, 30);

    @Autowired
    private Preferencias preferencias;
    @Autowired
    private ReceberActor receber;
    @Autowired
    private RegistrarOcorrenciaActor registrar;
    @Autowired
    private Cenario cenario;
    @Autowired
    private ContarParadosActor parados;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private MockMvc http;

    @DynamicPropertySource
    static void smtp(DynamicPropertyRegistry r) {
        r.add("spring.mail.port", DESTINOS::portaSmtp);
    }

    @AfterAll
    static void fechar() throws Exception {
        DESTINOS.close();
    }

    @Test
    void avisaSoOsFatosEscolhidosEUmaVez() throws Exception {
        long cliente = cenario.cliente("Loja");
        preferencias.configurar(cliente, List.of(
                new PreferenciaDTO(CodigoOcorrencia.ENTREGUE, Canal.EMAIL, "loja@cliente.test"),
                new PreferenciaDTO(CodigoOcorrencia.ENTREGUE, Canal.WEBHOOK, DESTINOS.urlWebhook())));
        var embarque = embarque(cliente);
        ocorrer(embarque, 0);
        ocorrer(embarque, 5);
        ocorrer(embarque, 5);

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            assertEquals(1, comEmbarque(DESTINOS.emails, "embarque " + embarque.id() + " foi entregue").size());
            assertEquals(1, comEmbarque(DESTINOS.webhooks, embarque.chaveCte()).size());
            assertEquals(2, contar(embarque, "ENVIADO"));
        });
        http.perform(get("/api/v1/avisos").with(Sessoes.cliente(cliente))).andExpect(jsonPath("$.itens.length()").value(2));
        String primeira = avisos(cliente, null);
        String segunda = avisos(cliente, JsonPath.read(primeira, "$.proximo"));
        assertNotEquals(JsonPath.<String>read(primeira, "$.itens[0].canal"), JsonPath.read(segunda, "$.itens[0].canal"));
        assertNull(JsonPath.<String>read(segunda, "$.proximo"));
        assertTrue(comEmbarque(DESTINOS.webhooks, embarque.chaveCte()).getFirst().contains("\"fato\":\"ENTREGUE\""));
        assertEquals(2, contar(embarque, null));
    }

    private String avisos(long cliente, String cursor) throws Exception {
        var pedido = get("/api/v1/avisos").param("limite", "1").with(Sessoes.cliente(cliente));
        return http.perform(cursor == null ? pedido : pedido.param("cursor", cursor)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void cursorDeAvisosEstranhoERecusado() {
        for (String cursor : List.of("x", "2026-12-27T10:00:00Z", "2026-12-27T10:00:00Z_1",
                "ontem_76acfa0a-4f2a-449e-89b1-0ff45f36bd0b")) {
            assertThrows(IllegalArgumentException.class, () -> PosicaoDoEnvio.ler(cursor));
        }
    }

    @Test
    void todoFatoTemTextoProprio() {
        assertEquals(CodigoOcorrencia.values().length,
                java.util.Arrays.stream(CodigoOcorrencia.values()).map(AvisoBuilder::texto).distinct().count());
    }

    @Test
    void tentaDeNovoEDesisteNaQuintaFalha() {
        long cliente = cenario.cliente("Falha");
        preferencias.configurar(cliente,
                List.of(new PreferenciaDTO(CodigoOcorrencia.AVARIA, Canal.WEBHOOK, "http://127.0.0.1:1/fechada")));
        var embarque = embarque(cliente);
        ocorrer(embarque, 3);
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            // Só o aviso deste teste: adiantar os outros prenderia a fila com o destino que goteja.
            jdbc.sql("update notificacao.envio set proxima_em = now() where estado = 'PENDENTE' and embarque_id = ?")
                    .param(embarque.id()).update();
            assertEquals(1, contar(embarque, "FALHOU"));
        });
        assertEquals(1, parados.enviosFalhos());
        assertEquals(0, parados.eventosParados());
        assertEquals(5, jdbc.sql("select tentativas from notificacao.envio where embarque_id = ?").param(embarque.id())
                .query(Integer.class).single());
    }

    @Test
    void destinoQueGotejaNaoPrendeOsAvisosDosOutros() {
        long lento = cenario.cliente("Lento");
        var itens = java.util.stream.IntStream.range(0, 20).mapToObj(i -> new PreferenciaDTO(
                CodigoOcorrencia.ENTREGUE, Canal.WEBHOOK, DESTINOS.urlWebhook().replace("/avisos", "/goteja?" + i))).toList();
        preferencias.configurar(lento, itens);
        ocorrer(embarque(lento), 5);
        long outro = cenario.cliente("Outro");
        preferencias.configurar(outro,
                List.of(new PreferenciaDTO(CodigoOcorrencia.ENTREGUE, Canal.WEBHOOK, DESTINOS.urlWebhook())));
        var embarque = embarque(outro);
        ocorrer(embarque, 5);
        await().atMost(Duration.ofSeconds(20)).until(() -> contar(embarque, "ENVIADO") == 1);
    }

    @Test
    void clienteConfiguraAsPropriasPreferenciasEVeOsPropriosAvisos() throws Exception {
        long cliente = cenario.cliente("API");
        configurar(cliente, "[{\"fato\": \"ATRASO\", \"canal\": \"EMAIL\", \"destino\": \"a@b.test\"}]")
                .andExpect(status().isNoContent());
        http.perform(get("/api/v1/preferencias").with(Sessoes.cliente(cliente)))
                .andExpect(jsonPath("$[0].destino").value("a@b.test"));
        http.perform(get("/api/v1/preferencias").param("clienteId", String.valueOf(cliente))
                .with(Sessoes.cliente(cenario.cliente("Curioso")))).andExpect(jsonPath("$.length()").value(0));
        configurar(cliente, "[{\"fato\": \"ATRASO\", \"canal\": \"EMAIL\", \"destino\": \"a@b.test,c@d.test\"}]")
                .andExpect(status().isBadRequest());
        configurar(cliente, "[null]").andExpect(status().isBadRequest());
        configurar(cliente, "[{\"fato\": \"ATRASO\", \"canal\": \"WEBHOOK\", \"destino\": \"sem endereço\"}]")
                .andExpect(status().isBadRequest());
        http.perform(get("/api/v1/avisos").with(Sessoes.cliente(cliente))).andExpect(jsonPath("$.itens.length()").value(0));
        http.perform(get("/api/v1/avisos").with(Sessoes.operador())).andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions configurar(long cliente, String corpo) throws Exception {
        return http.perform(put("/api/v1/preferencias").with(Sessoes.cliente(cliente)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private EmbarqueDTO embarque(long cliente) {
        cenario.transportadora("Aviso", ROTA, 50, 5);
        return cenario.embarque(cliente, ROTA, cenario.nota(cliente));
    }

    private void ocorrer(EmbarqueDTO e, int codigo) {
        long recebimento = receber.executar(CanalDeEntrada.WEBHOOK, e.transportadoraId(), "teste");
        registrar.porChave(recebimento, e.transportadoraId(), e.chaveCte(),
                new Ocorrencia(codigo, EM.plusHours(codigo), ""));
    }

    private long contar(EmbarqueDTO e, String estado) {
        return jdbc.sql("select count(*) from notificacao.envio where embarque_id = :e and (cast(:s as text) is null or estado = :s)")
                .param("e", e.id()).param("s", estado).query(Long.class).single();
    }

    private static List<String> comEmbarque(List<String> mensagens, String trecho) {
        return mensagens.stream().filter(m -> m.contains(trecho)).toList();
    }
}
