package br.ariel.acesso.actor;

import br.ariel.acesso.dao.IClienteDAO;
import br.ariel.acesso.dto.ClienteDTO;
import br.ariel.comum.builder.PaginaBuilder;
import br.ariel.comum.dominio.CursorNumerico;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dto.PaginaDTO;
import org.springframework.stereotype.Component;

@Component
public class ListarClientesActor {

    private final IClienteDAO clientes;

    ListarClientesActor(IClienteDAO clientes) {
        this.clientes = clientes;
    }

    public PaginaDTO<ClienteDTO> executar(String cursor, Integer limite) {
        return PaginaBuilder.resposta(clientes.listar(CursorNumerico.ler(cursor), Limite.de(limite)),
                c -> new ClienteDTO(c.id(), c.cnpj(), c.nome()));
    }
}
