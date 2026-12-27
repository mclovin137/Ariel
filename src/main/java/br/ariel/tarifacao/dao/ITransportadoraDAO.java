package br.ariel.tarifacao.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.tarifacao.dominio.Transportadora;
import java.util.Optional;

public interface ITransportadoraDAO {

    /** Por nome. {@code depoisDe} é o id do último já visto; nulo começa do início. */
    Pagina<Transportadora> listar(Long depoisDe, Limite limite);

    Optional<Transportadora> buscar(long id);

    /** Falso se não existe. A trava põe em fila as mudanças de tabela da mesma transportadora. */
    boolean travar(long id);

    long criar(String cnpj, String nome);
}
