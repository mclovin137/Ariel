package br.ariel.acesso.actor;

import br.ariel.acesso.dao.IClienteDAO;
import org.springframework.stereotype.Component;

@Component
public class CriarClienteActor {

    private final IClienteDAO clientes;

    CriarClienteActor(IClienteDAO clientes) {
        this.clientes = clientes;
    }

    public long executar(String cnpj, String nome) {
        return clientes.criar(cnpj, nome);
    }
}
