package br.ariel;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Optional;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.support.TestPropertySourceUtils;

/** Cria um banco descartável por contexto no PostgreSQL das variáveis PGHOST, PGPORT, PGUSER e PGPASSWORD. */
public class BancoDeTeste implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final String SERVIDOR = "jdbc:postgresql://" + variavel("PGHOST", "localhost") + ":"
            + variavel("PGPORT", "5432") + "/";
    private static final String USUARIO = variavel("PGUSER", "ariel");
    private static final String SENHA = variavel("PGPASSWORD", "ariel");

    @Override
    public void initialize(ConfigurableApplicationContext contexto) {
        String banco = "ariel_teste_" + System.nanoTime();
        executar("create database " + banco);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> executar("drop database if exists " + banco
                + " with (force)")));
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(contexto,
                "spring.datasource.url=" + SERVIDOR + banco, "spring.datasource.username=" + USUARIO,
                "spring.datasource.password=" + SENHA, "server.servlet.session.cookie.secure=false",
                "management.server.port=");
    }

    private static void executar(String sql) {
        try (Connection c = DriverManager.getConnection(SERVIDOR + "postgres", USUARIO, SENHA);
             var comando = c.createStatement()) {
            comando.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("PostgreSQL de teste indisponível em " + SERVIDOR, e);
        }
    }

    private static String variavel(String nome, String padrao) {
        return Optional.ofNullable(System.getenv(nome)).filter(v -> !v.isBlank()).orElse(padrao);
    }
}
