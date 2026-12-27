package br.ariel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** O contrato versionado é o que o código publica. Para gravar de novo: mvn test -Dtest=OpenApiTest -Dopenapi.gravar=true */
@TesteIntegrado
@TestPropertySource(properties = "springdoc.api-docs.enabled=true")
class OpenApiTest {

    private static final Path CONTRATO = Path.of("docs/api/openapi.json");

    @Autowired
    private MockMvc http;

    @Test
    void contratoVersionadoEIgualAoCodigo() throws Exception {
        String publicado = organizar(http.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8));
        if (Boolean.getBoolean("openapi.gravar")) {
            Files.writeString(CONTRATO, publicado);
        }
        assertEquals(Files.readString(CONTRATO), publicado, "a API mudou: grave o contrato de novo e revise a diferença");
    }

    /** Chaves em ordem alfabética: a diferença no Git mostra só o que mudou. */
    private static String organizar(String json) {
        var mapa = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT, SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .build();
        return mapa.writeValueAsString(mapa.readValue(json, Object.class)) + "\n";
    }
}
