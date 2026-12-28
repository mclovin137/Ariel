package br.ariel.acesso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ariel.Sessoes;
import br.ariel.TesteIntegrado;
import br.ariel.acesso.actor.CriarUsuarioActor;
import br.ariel.acesso.dominio.Conta;
import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.dto.NovoUsuarioDTO;
import br.ariel.acesso.integracao.Identidade;
import br.ariel.acesso.integracao.LimiteDeLogin;
import br.ariel.acesso.integracao.Usuario;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

@TesteIntegrado
class AcessoTest {

    @Autowired
    private MockMvc http;
    @Autowired
    private CriarUsuarioActor criarUsuario;
    @Autowired
    private UserDetailsService usuarios;

    @Test
    void loginAbreSessaoESenhaErradaDa401() throws Exception {
        http.perform(post("/api/v1/login").with(csrf()).param("username", "operador@ariel.test").param("password", "errada"))
                .andExpect(status().isUnauthorized());
        var resposta = http.perform(post("/api/v1/login").with(csrf()).param("username", "Operador@Ariel.test")
                .param("password", "senha-so-de-teste")).andExpect(status().isNoContent()).andReturn();
        var sessao = (MockHttpSession) resposta.getRequest().getSession(false);
        http.perform(get("/api/v1/eu").session(sessao)).andExpect(jsonPath("$.papel").value("OPERADOR"));
    }

    @Test
    void semLoginDa401ESemCsrfDa403() throws Exception {
        http.perform(get("/api/v1/eu")).andExpect(status().isUnauthorized());
        http.perform(post("/api/v1/login").param("username", "a").param("password", "b")).andExpect(status().isForbidden());
        http.perform(get("/api/v1/csrf")).andExpect(status().isNoContent());
    }

    @Test
    void documentacaoAoVivoFicaDesligadaForaDoDesenvolvimento() throws Exception {
        for (String caminho : java.util.List.of("/v3/api-docs", "/swagger-ui.html", "/swagger-ui/index.html")) {
            http.perform(get(caminho)).andExpect(status().isUnauthorized());
            http.perform(get(caminho).with(Sessoes.operador())).andExpect(status().isNotFound());
        }
    }

    @Test
    void operadorCadastraEClienteNao() throws Exception {
        String novo = "{\"cnpj\": \"12ABC34501DE35\", \"nome\": \"Loja Miranda\"}";
        http.perform(post("/api/v1/clientes").with(Sessoes.operador()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(novo)).andExpect(status().isCreated());
        http.perform(get("/api/v1/clientes").param("limite", "200").with(Sessoes.operador()))
                .andExpect(jsonPath("$.itens[?(@.cnpj == '12ABC34501DE35')].nome").value("Loja Miranda"));
        http.perform(get("/api/v1/clientes").with(Sessoes.cliente(1))).andExpect(status().isForbidden());
        http.perform(post("/api/v1/usuarios").with(Sessoes.cliente(1)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"x@y.test\",\"senha\":\"123456789012\",\"papel\":\"OPERADOR\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void nomeDeClienteLongoDemaisDa400() throws Exception {
        String novo = "{\"cnpj\": \"12ABC34501DE35\", \"nome\": \"" + "x".repeat(61) + "\"}";
        http.perform(post("/api/v1/clientes").with(Sessoes.operador()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(novo)).andExpect(status().isBadRequest());
    }

    @Test
    void clienteSoAgeEVeEmNomeProprio() {
        var identidade = new Identidade();
        try {
            assertThrows(IllegalStateException.class, identidade::atual);
            entrar(new Usuario(1, "c@y.test", "x", Papel.CLIENTE, 7L));
            assertEquals(7, identidade.clienteDaOperacao(99L));
            assertTrue(identidade.podeVer(7));
            assertFalse(identidade.podeVer(99));
            entrar(new Usuario(2, "o@y.test", "x", Papel.OPERADOR, null));
            assertEquals(99, identidade.clienteDaOperacao(99L));
            assertTrue(identidade.podeVer(99));
            assertThrows(IllegalArgumentException.class, () -> identidade.clienteDaOperacao(null));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static void entrar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
    }

    @Test
    void usuarioPrecisaDeSenhaLonga() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> criarUsuario.executar("a@b.test", "curta", Papel.OPERADOR, null));
        http.perform(post("/api/v1/usuarios").with(Sessoes.operador()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"novo@y.test\",\"senha\":\"123456789012\",\"papel\":\"OPERADOR\"}"))
                .andExpect(status().isCreated());
        assertEquals(Papel.OPERADOR, ((Usuario) usuarios.loadUserByUsername("NOVO@y.test")).papel());
    }

    @Test
    void limiteValeParaCaminhoCodificadoEPorConta() throws Exception {
        assertEquals(429, ultimoDe(11, "/api/v1/login", i -> "10.9.9.1", i -> "x" + i + "@y.test"));
        assertEquals(429, ultimoDe(11, "/api/v1/%6cogin", i -> "10.9.9.2", i -> "x" + i + "@y.test"));
        assertEquals(429, ultimoDe(31, "/api/v1/login", i -> "10.9.8." + i, i -> "alvo@y.test"));
    }

    @Test
    void nomeGiganteERecusadoAntesDeOcuparMemoria() throws Exception {
        for (int i = 0; i < 12; i++) {
            http.perform(post("/api/v1/login").with(csrf()).with(r -> {
                r.setRemoteAddr("10.9.9.3");
                return r;
            }).param("username", "x".repeat(255)).param("password", "y")).andExpect(status().isUnauthorized());
        }
    }

    private int ultimoDe(int vezes, String caminho, IntFunction<String> ip, IntFunction<String> conta) throws Exception {
        int status = 0;
        for (int i = 1; i <= vezes; i++) {
            String endereco = ip.apply(i);
            status = http.perform(post(URI.create(caminho)).with(csrf()).with(r -> {
                r.setRemoteAddr(endereco);
                return r;
            }).param("username", conta.apply(i)).param("password", "errada")).andReturn().getResponse().getStatus();
            assertEquals(i == vezes ? 429 : 401, status);
        }
        return status;
    }

    @Test
    void limitaTentativasPorEnderecoEJanela() {
        var agora = new Instant[] {Instant.EPOCH};
        var limite = new LimiteDeLogin(new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zona) {
                return this;
            }

            @Override
            public Instant instant() {
                return agora[0];
            }
        });
        for (int i = 0; i < 10; i++) {
            assertTrue(limite.permitir("a", 10));
        }
        assertFalse(limite.permitir("a", 10));
        assertTrue(limite.permitir("b", 10));
        assertEquals(2, limite.chavesGuardadas());
        agora[0] = agora[0].plus(Duration.ofSeconds(121));
        assertTrue(limite.permitir("a", 10));
        assertEquals(1, limite.chavesGuardadas());
    }

    @Test
    void senhaEHashNaoAparecemEmTexto() {
        assertFalse(new NovoUsuarioDTO("a@b.test", "senha-secreta", Papel.OPERADOR, null).toString().contains("secreta"));
        assertFalse(new Conta(1, "a@b.test", "hash-secreto", Papel.OPERADOR, null).toString().contains("secreto"));
    }

    @Test
    void cadastroRecusadoNaoVira500() throws Exception {
        String cliente = "{\"cnpj\": \"12ABC34501DE77\", \"nome\": \"Loja\"}";
        cadastrar("/api/v1/clientes", cliente).andExpect(status().isCreated());
        cadastrar("/api/v1/clientes", cliente).andExpect(status().isConflict());
        cadastrar("/api/v1/clientes", cliente.replace("77", "78").replace("Loja", "a\\u0000")).andExpect(status().isBadRequest());
        String usuario = "{\"email\":\"v@y.test\",\"senha\":\"123456789012\",\"papel\":\"CLIENTE\",\"clienteId\":%s}";
        cadastrar("/api/v1/usuarios", usuario.formatted("null")).andExpect(status().isBadRequest());
        cadastrar("/api/v1/usuarios", usuario.formatted("999999")).andExpect(status().isBadRequest());
    }

    @Test
    void paginasDeClientesNaoRepetemNemPulamNomesIguais() throws Exception {
        var criados = new java.util.ArrayList<Integer>();
        for (int i = 0; i < 3; i++) {
            String corpo = "{\"cnpj\": \"12ABC34502DE%02d\", \"nome\": \"  Página\"}".formatted(i);
            criados.add(JsonPath.read(cadastrar("/api/v1/clientes", corpo).andReturn().getResponse().getContentAsString(), "$.id"));
        }
        var vistos = new java.util.ArrayList<Integer>();
        String cursor = null;
        do {
            var pedido = get("/api/v1/clientes").param("limite", "2").with(Sessoes.operador());
            var corpo = http.perform(cursor == null ? pedido : pedido.param("cursor", cursor)).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
            vistos.addAll(JsonPath.<java.util.List<Integer>>read(corpo, "$.itens[*].id"));
            cursor = JsonPath.read(corpo, "$.proximo");
        } while (cursor != null);
        assertEquals(vistos.size(), new java.util.HashSet<>(vistos).size());
        assertEquals(criados, vistos.stream().filter(criados::contains).toList());
        for (var errado : java.util.Map.of("limite", "201", "cursor", "x").entrySet()) {
            http.perform(get("/api/v1/clientes").param(errado.getKey(), errado.getValue()).with(Sessoes.operador()))
                    .andExpect(status().isBadRequest());
        }
    }

    private org.springframework.test.web.servlet.ResultActions cadastrar(String caminho, String corpo) throws Exception {
        return http.perform(post(caminho).with(Sessoes.operador()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }
}
