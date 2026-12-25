package br.ariel.tarifacao.dao;

import br.ariel.tarifacao.dominio.Transportadora;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TransportadoraDAO {

    private final JdbcClient jdbc;

    TransportadoraDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Transportadora> listar(int limite) {
        return jdbc.sql("select id, cnpj, nome from tarifacao.transportadora order by nome limit ?").param(limite)
                .query(Transportadora.class).list();
    }

    public Optional<Transportadora> buscar(long id) {
        return jdbc.sql("select id, cnpj, nome from tarifacao.transportadora where id = ?").param(id)
                .query(Transportadora.class).optional();
    }

    /** Falso se não existe. A trava põe em fila as mudanças de tabela da mesma transportadora. */
    public boolean travar(long id) {
        return jdbc.sql("select id from tarifacao.transportadora where id = ? for update").param(id).query(Long.class)
                .optional().isPresent();
    }

    public long criar(String cnpj, String nome) {
        try {
            return jdbc.sql("insert into tarifacao.transportadora (cnpj, nome) values (?, ?) returning id").params(cnpj, nome)
                    .query(Long.class).single();
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("já existe transportadora com esse CNPJ", e);
        }
    }
}
