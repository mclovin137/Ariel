package br.ariel.acesso.rotina;

import br.ariel.acesso.actor.CriarPrimeiroOperadorActor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Cria o primeiro operador num banco vazio. A senha vem do ambiente e nunca do repositório. */
@Component
@ConditionalOnProperty("ariel.operador.email")
class PrimeiroOperadorRotina implements ApplicationRunner {

    private final CriarPrimeiroOperadorActor criar;
    private final String email;
    private final String senha;

    PrimeiroOperadorRotina(CriarPrimeiroOperadorActor criar, @Value("${ariel.operador.email}") String email,
                           @Value("${ariel.operador.senha}") String senha) {
        this.criar = criar;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        criar.executar(email, senha);
    }
}
