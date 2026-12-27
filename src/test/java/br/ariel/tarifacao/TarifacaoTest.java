package br.ariel.tarifacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ariel.Sessoes;
import br.ariel.TesteIntegrado;
import br.ariel.tarifacao.actor.BuscarTabelaActor;
import br.ariel.tarifacao.actor.BuscarTransportadoraActor;
import br.ariel.tarifacao.actor.BuscarVigentesActor;
import br.ariel.tarifacao.actor.CriarRascunhoActor;
import br.ariel.tarifacao.actor.CriarTransportadoraActor;
import br.ariel.tarifacao.actor.ListarTabelasActor;
import br.ariel.tarifacao.actor.ListarTransportadorasActor;
import br.ariel.tarifacao.actor.PublicarTabelaActor;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.Condicoes;
import br.ariel.tarifacao.dominio.Rota;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@TesteIntegrado
class TarifacaoTest {

    private static final LocalDate HOJE = LocalDate.now(Calendario.FUSO);
    private static final Condicoes CONDICOES = new Condicoes(9_000, 30, 15, 450, 0, 3);

    @Autowired
    private CriarTransportadoraActor criarTransportadora;
    @Autowired
    private BuscarTransportadoraActor buscarTransportadora;
    @Autowired
    private ListarTransportadorasActor listarTransportadoras;
    @Autowired
    private CriarRascunhoActor criarRascunho;
    @Autowired
    private PublicarTabelaActor publicar;
    @Autowired
    private ListarTabelasActor listarTabelas;
    @Autowired
    private BuscarTabelaActor buscarTabela;
    @Autowired
    private BuscarVigentesActor buscarVigentes;
    @Autowired
    private MockMvc http;

    @Test
    void trocaDeVersaoEncerraAAnteriorSemMexerNoPassado() {
        long transportadora = criarTransportadora.executar("11111111000101", "Troca");
        var rota = new Rota("GO", "SP");
        long v1 = publicada(transportadora, rota, HOJE.minusDays(30));
        long v2 = criarRascunho.executar(transportadora, rota, HOJE.plusDays(5), CONDICOES, TabelasDeTeste.faixas());
        assertEquals(v1, vigente(rota, HOJE.plusDays(9)));

        publicar.executar(v2);

        assertEquals(v1, vigente(rota, HOJE.plusDays(4)));
        assertEquals(v2, vigente(rota, HOJE.plusDays(5)));
        assertEquals(TabelasDeTeste.faixas(), buscarTabela.executar(v2).orElseThrow().faixas());
        assertThrows(IllegalStateException.class, () -> publicar.executar(v2));
    }

    @Test
    void naoTrocaPrecoDeHojeNemPublicaAntesDeVersaoFutura() {
        long transportadora = criarTransportadora.executar("11111111000102", "Hoje");
        var rota = new Rota("MG", "SP");
        publicada(transportadora, rota, HOJE.minusDays(30));
        long hoje = criarRascunho.executar(transportadora, rota, HOJE, CONDICOES, TabelasDeTeste.faixas());
        assertTrue(assertThrows(IllegalStateException.class, () -> publicar.executar(hoje)).getMessage()
                .contains("a partir de amanhã"));
        publicada(transportadora, rota, HOJE.plusDays(20));
        long antes = criarRascunho.executar(transportadora, rota, HOJE.plusDays(10), CONDICOES, TabelasDeTeste.faixas());
        assertTrue(assertThrows(IllegalStateException.class, () -> publicar.executar(antes)).getMessage()
                .contains("escolha um início posterior"));
    }

    @Test
    void apiCadastraPublicaEExporta() throws Exception {
        http.perform(post("/api/v1/transportadoras").with(Sessoes.operador()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"cnpj\":\"11111111000103\",\"nome\":\"API\"}"))
                .andExpect(status().isCreated());
        http.perform(post("/api/v1/transportadoras").with(Sessoes.operador()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"cnpj\":\"11111111000103\",\"nome\":\"API\"}"))
                .andExpect(status().isConflict());
        long id = listarTransportadoras.executar(null, 200).itens().stream().filter(t -> t.nome().equals("API")).findFirst().orElseThrow().id();
        assertEquals("API", buscarTransportadora.executar(id).orElseThrow().nome());

        criarTabela(id, "0;100;95\\n200;;78").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("falta uma faixa de 100 a 200 kg"));
        criarTabela(id, "0;100;95\\n100;;78").andExpect(status().isCreated());
        long tabela = listarTabelas.executar(null, 200).itens().stream().filter(t -> t.transportadora().equals("API")).findFirst().orElseThrow().id();
        http.perform(post("/api/v1/tabelas/{id}/publicacao", tabela).with(Sessoes.cliente(1)).with(csrf()))
                .andExpect(status().isForbidden());
        http.perform(post("/api/v1/tabelas/{id}/publicacao", tabela).with(Sessoes.operador()).with(csrf()))
                .andExpect(status().isNoContent());
        http.perform(get("/api/v1/tabelas/{id}/faixas.csv", tabela).with(Sessoes.operador()))
                .andExpect(content().string("de_kg;ate_kg;valor_kg_centavos\n0;100;95\n100;;78\n"));
        http.perform(get("/api/v1/tabelas").with(Sessoes.operador())).andExpect(jsonPath("$.itens[0].publicada").exists());
        http.perform(get("/api/v1/transportadoras").with(Sessoes.operador())).andExpect(status().isOk());
    }

    @Test
    void paginasDeTabelasSeguemTransportadoraRotaEVersao() {
        // Duas transportadoras de mesmo nome: sem o id na ordem, a segunda página misturaria as duas.
        var criadas = new java.util.ArrayList<Long>();
        for (String cnpj : java.util.List.of("11111111000111", "11111111000112")) {
            long transportadora = criarTransportadora.executar(cnpj, "  Mesma");
            long v1 = rascunho(transportadora, "GO");
            long v2 = rascunho(transportadora, "GO");
            criadas.addAll(java.util.List.of(rascunho(transportadora, "BA"), v2, v1));
        }
        var vistas = new java.util.ArrayList<Long>();
        String cursor = null;
        do {
            var pagina = listarTabelas.executar(cursor, 2);
            pagina.itens().forEach(t -> vistas.add(t.id()));
            cursor = pagina.proximo();
        } while (cursor != null);
        assertEquals(criadas, vistas.stream().filter(criadas::contains).toList());
        assertEquals(vistas.size(), new java.util.HashSet<>(vistas).size());
    }

    private long rascunho(long transportadora, String origem) {
        return criarRascunho.executar(transportadora, new Rota(origem, "RO"), HOJE, CONDICOES, TabelasDeTeste.faixas());
    }

    @Test
    void recusaTransportadoraInexistenteEUfInvalida() {
        assertThrows(IllegalArgumentException.class, () -> criarRascunho.executar(-1, new Rota("GO", "SP"), HOJE,
                CONDICOES, TabelasDeTeste.faixas()));
        assertThrows(IllegalArgumentException.class, () -> new Rota("go", "SP"));
    }

    private org.springframework.test.web.servlet.ResultActions criarTabela(long transportadora, String faixas)
            throws Exception {
        return http.perform(post("/api/v1/tabelas").with(Sessoes.operador()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"transportadoraId": %d, "ufOrigem": "GO", "ufDestino": "DF", "inicio": "%s",
                         "condicoes": {"freteMinimoCentavos": 9000, "adValoremBp": 30, "grisBp": 15,
                                       "pedagio100kgCentavos": 450, "tdeCentavos": 0, "prazoDiasUteis": 3},
                         "faixasCsv": "de_kg;ate_kg;valor_kg_centavos\\n%s"}""".formatted(transportadora, HOJE, faixas)));
    }

    private long publicada(long transportadora, Rota rota, LocalDate inicio) {
        long id = criarRascunho.executar(transportadora, rota, inicio, CONDICOES, TabelasDeTeste.faixas());
        publicar.executar(id);
        return id;
    }

    private long vigente(Rota rota, LocalDate dia) {
        var vigentes = buscarVigentes.executar(rota, dia);
        assertEquals(1, vigentes.size());
        return vigentes.getFirst().tabela().id();
    }
}
