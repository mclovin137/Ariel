package br.ariel.acesso.dao;

import br.ariel.acesso.dominio.Cliente;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import java.util.Optional;

public interface IClienteDAO {

    /** Por nome. {@code depoisDe} é o id do último já visto; nulo começa do início. */
    Pagina<Cliente> listar(Long depoisDe, Limite limite);

    Optional<Cliente> buscar(long id);

    long criar(String cnpj, String nome);
}
