package br.ariel.acesso.dao;

import br.ariel.acesso.dominio.Cliente;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ClienteDAO implements IClienteDAO {

    private final JdbcClient jdbc;

    ClienteDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Pagina<Cliente> listar(Long depoisDe, Limite limite) {
        String corte = depoisDe == null ? ""
                : " where (nome, id) > (select nome, id from acesso.cliente where id = :depois)";
        return Pagina.de(jdbc.sql("select id, cnpj, nome from acesso.cliente" + corte + " order by nome, id limit :limite")
                .param("depois", depoisDe).param("limite", limite.comSobra()).query(Cliente.class).list(), limite, Cliente::id);
    }

    @Override
    public Optional<Cliente> buscar(long id) {
        return jdbc.sql("select id, cnpj, nome from acesso.cliente where id = ?").param(id).query(Cliente.class).optional();
    }

    @Override
    public long criar(String cnpj, String nome) {
        return jdbc.sql("insert into acesso.cliente (cnpj, nome) values (?, ?) returning id").params(cnpj, nome)
                .query(Long.class).single();
    }
}
