package br.ariel.acesso;

import br.ariel.acesso.dominio.Papel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Cria o primeiro operador num banco vazio. A senha vem do ambiente e nunca do repositório. */
@Component
@ConditionalOnProperty("ariel.operador.email")
class PrimeiroOperador implements ApplicationRunner {

    private final Cadastros cadastros;
    private final String email;
    private final String senha;

    PrimeiroOperador(Cadastros cadastros, @Value("${ariel.operador.email}") String email,
                     @Value("${ariel.operador.senha}") String senha) {
        this.cadastros = cadastros;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (cadastros.semUsuarios()) {
            cadastros.criarUsuario(email, senha, Papel.OPERADOR, null);
        }
    }
}
