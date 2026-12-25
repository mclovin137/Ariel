package br.ariel.acesso.dao;

import br.ariel.acesso.dominio.Cliente;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteDAO {

    private final JdbcClient jdbc;

    ClienteDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Cliente> listar(int limite) {
        return jdbc.sql("select id, cnpj, nome from acesso.cliente order by nome limit ?").param(limite)
                .query(Cliente.class).list();
    }

    public Optional<Cliente> buscar(long id) {
        return jdbc.sql("select id, cnpj, nome from acesso.cliente where id = ?").param(id).query(Cliente.class).optional();
    }

    public long criar(String cnpj, String nome) {
        return jdbc.sql("insert into acesso.cliente (cnpj, nome) values (?, ?) returning id").params(cnpj, nome)
                .query(Long.class).single();
    }
}
