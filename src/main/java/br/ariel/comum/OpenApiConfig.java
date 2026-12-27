package br.ariel.comum;

import br.ariel.comum.dominio.Limite;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Completa o OpenAPI com o que não está em classe REST: sessão, CSRF, login e saída. Desligado fora do desenvolvimento. */
@Configuration
@ConditionalOnBooleanProperty("springdoc.api-docs.enabled")
class OpenApiConfig {

    private static final String SESSAO = "sessao";
    private static final String CSRF = "csrf";
    private static final List<String> SEM_SESSAO = List.of("/api/v1/csrf", "/api/v1/login",
            "/api/v1/webhooks/ocorrencias/{transportadoraId}");

    @Bean
    OpenAPI ariel() {
        return new OpenAPI()
                .info(new Info().title("Ariel").version("v1")
                        .description("Leia GET /api/v1/csrf antes de escrever e devolva o cookie XSRF-TOKEN no cabeçalho X-XSRF-TOKEN."))
                .servers(List.of(new Server().url("/")))
                .components(new Components()
                        .addSecuritySchemes(SESSAO, chave(SecurityScheme.In.COOKIE, "JSESSIONID"))
                        .addSecuritySchemes(CSRF, chave(SecurityScheme.In.HEADER, "X-XSRF-TOKEN")))
                .addSecurityItem(new SecurityRequirement().addList(SESSAO).addList(CSRF));
    }

    @Bean
    OpenApiCustomizer loginESaida() {
        return api -> {
            api.path("/api/v1/login", new PathItem().post(login()));
            api.path("/api/v1/logout", new PathItem().post(new Operation().addTagsItem("acesso-rest").operationId("sair")
                    .responses(respostas("204", "Sessão encerrada"))));
            SEM_SESSAO.stream().map(api.getPaths()::get).flatMap(p -> p.readOperations().stream())
                    .forEach(o -> o.setSecurity(List.of()));
        };
    }

    /** Erro com corpo segue sempre o mesmo formato, e o tamanho da página tem o mesmo teto em toda listagem. */
    @Bean
    OpenApiCustomizer errosELimites() {
        return api -> api.getPaths().values().stream().flatMap(p -> p.readOperations().stream()).forEach(o -> {
            o.getResponses().addApiResponse("default", erro());
            Stream.ofNullable(o.getParameters()).flatMap(List::stream).filter(p -> "limite".equals(p.getName()))
                    .forEach(p -> p.schema(new IntegerSchema().minimum(BigDecimal.ONE)
                            .maximum(BigDecimal.valueOf(Limite.MAXIMO))));
        });
    }

    private static ApiResponse erro() {
        var corpo = new ObjectSchema();
        corpo.addProperty("title", new StringSchema());
        corpo.addProperty("status", new IntegerSchema());
        corpo.addProperty("detail", new StringSchema());
        return resposta("Erro; sem corpo quando é 401 ou 403").content(new Content()
                .addMediaType("application/problem+json", new MediaType().schema(corpo)));
    }

    private static Operation login() {
        var formulario = new ObjectSchema();
        formulario.addProperty("username", new StringSchema());
        formulario.addProperty("password", new StringSchema());
        formulario.setRequired(List.of("username", "password"));
        return new Operation().addTagsItem("acesso-rest").operationId("entrar")
                .requestBody(new RequestBody().required(true).content(new Content()
                        .addMediaType("application/x-www-form-urlencoded", new MediaType().schema(formulario))))
                .responses(respostas("204", "Sessão aberta").addApiResponse("401", resposta("E-mail ou senha errados"))
                        .addApiResponse("403", resposta("Sem o token CSRF"))
                        .addApiResponse("429", resposta("Tentativas demais")));
    }

    private static ApiResponses respostas(String codigo, String descricao) {
        return new ApiResponses().addApiResponse(codigo, resposta(descricao));
    }

    private static ApiResponse resposta(String descricao) {
        return new ApiResponse().description(descricao);
    }

    private static SecurityScheme chave(SecurityScheme.In onde, String nome) {
        return new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(onde).name(nome);
    }
}
