package br.ariel.acesso.dao;

import br.ariel.acesso.dominio.Cliente;
import java.util.List;
import java.util.Optional;

public interface IClienteDAO {

    List<Cliente> listar(int limite);

    Optional<Cliente> buscar(long id);

    long criar(String cnpj, String nome);
}
