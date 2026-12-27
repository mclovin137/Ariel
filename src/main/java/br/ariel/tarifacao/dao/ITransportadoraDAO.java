package br.ariel.tarifacao.dao;

import br.ariel.tarifacao.dominio.Transportadora;
import java.util.List;
import java.util.Optional;

public interface ITransportadoraDAO {

    List<Transportadora> listar(int limite);

    Optional<Transportadora> buscar(long id);

    /** Falso se não existe. A trava põe em fila as mudanças de tabela da mesma transportadora. */
    boolean travar(long id);

    long criar(String cnpj, String nome);
}
