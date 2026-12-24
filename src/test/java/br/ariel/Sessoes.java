package br.ariel;

import br.ariel.acesso.Papel;
import br.ariel.acesso.Usuario;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Usuários prontos para o MockMvc. */
public final class Sessoes {

    private Sessoes() {
    }

    public static RequestPostProcessor operador() {
        return SecurityMockMvcRequestPostProcessors.user(new Usuario(1, "operador@ariel.test", "x", Papel.OPERADOR, null));
    }

    public static RequestPostProcessor cliente(long clienteId) {
        return SecurityMockMvcRequestPostProcessors.user(
                new Usuario(2, "cliente@ariel.test", "x", Papel.CLIENTE, clienteId));
    }
}
