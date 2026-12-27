package br.ariel.roteirizacao.rest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ariel.Sessoes;
import br.ariel.TesteIntegrado;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@TesteIntegrado
class RotasRESTTest {

    @Autowired
    private MockMvc http;

    @Test
    void devolveDistanciaTempoEPedagioDaMesmaRota() throws Exception {
        consultar("", "GYN", "UDI").andExpect(jsonPath("$.metros").value(340_000))
                .andExpect(jsonPath("$.segundos").value(15_300)).andExpect(jsonPath("$.pedagioCentavos").value(1_600))
                .andExpect(jsonPath("$.cidades[1].nome").value("Itumbiara"));
    }

    @Test
    void comparaOsSeisAlgoritmos() throws Exception {
        consultar("/comparacao", "CGB", "SAO").andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[?(@.algoritmo == 'A_ESTRELA')].otimo").value(true));
    }

    @Test
    void semMapaInstaladoDa404ECidadeErradaDa400() throws Exception {
        consultar("/mapa", "GYN", "SAO").andExpect(status().isNotFound());
        consultar("", "GYN", "ZZZ").andExpect(status().isBadRequest());
        http.perform(get("/api/v1/rotas/cidades").with(Sessoes.cliente(1))).andExpect(jsonPath("$.length()").value(14));
    }

    private ResultActions consultar(String caminho, String de, String para) throws Exception {
        return http.perform(get("/api/v1/rotas" + caminho).param("de", de).param("para", para)
                .param("criterio", "DISTANCIA").with(Sessoes.cliente(1)));
    }
}
