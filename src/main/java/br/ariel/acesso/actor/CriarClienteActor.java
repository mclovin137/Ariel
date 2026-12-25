package br.ariel.acesso.actor;

import br.ariel.acesso.dao.ClienteDAO;
import org.springframework.stereotype.Component;

@Component
public class CriarClienteActor {

    private final ClienteDAO clientes;

    CriarClienteActor(ClienteDAO clientes) {
        this.clientes = clientes;
    }

    public long executar(String cnpj, String nome) {
        return clientes.criar(cnpj, nome);
    }
}
