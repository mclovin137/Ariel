package br.ariel.acesso.actor;

import br.ariel.acesso.dao.IContaDAO;
import br.ariel.acesso.dominio.Papel;
import org.springframework.stereotype.Component;

/** Num banco sem usuários, ninguém conseguiria entrar para criar o primeiro. */
@Component
public class CriarPrimeiroOperadorActor {

    private final IContaDAO contas;
    private final CriarUsuarioActor criar;

    CriarPrimeiroOperadorActor(IContaDAO contas, CriarUsuarioActor criar) {
        this.contas = contas;
        this.criar = criar;
    }

    public void executar(String email, String senha) {
        if (contas.nenhuma()) {
            criar.executar(email, senha, Papel.OPERADOR, null);
        }
    }
}
