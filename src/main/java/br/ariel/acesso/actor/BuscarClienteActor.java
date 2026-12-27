package br.ariel.acesso.actor;

import br.ariel.acesso.dao.IClienteDAO;
import br.ariel.acesso.dominio.Cliente;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Usado pela contratação para saber quem é o tomador do frete. */
@Component
public class BuscarClienteActor {

    private final IClienteDAO clientes;

    BuscarClienteActor(IClienteDAO clientes) {
        this.clientes = clientes;
    }

    public Optional<Cliente> executar(long id) {
        return clientes.buscar(id);
    }
}
