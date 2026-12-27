package br.ariel.acesso.actor;

import br.ariel.acesso.dao.IClienteDAO;
import br.ariel.acesso.dto.ClienteDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ListarClientesActor {

    private static final int LIMITE = 1_000;

    private final IClienteDAO clientes;

    ListarClientesActor(IClienteDAO clientes) {
        this.clientes = clientes;
    }

    public List<ClienteDTO> executar() {
        return clientes.listar(LIMITE).stream().map(c -> new ClienteDTO(c.id(), c.cnpj(), c.nome())).toList();
    }
}
