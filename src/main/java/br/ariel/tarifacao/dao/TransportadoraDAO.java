package br.ariel.tarifacao.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.tarifacao.dominio.Transportadora;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class TransportadoraDAO implements ITransportadoraDAO {

    private final JdbcClient jdbc;

    TransportadoraDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Pagina<Transportadora> listar(Long depoisDe, Limite limite) {
        String corte = depoisDe == null ? ""
                : " where (nome, id) > (select nome, id from tarifacao.transportadora where id = :depois)";
        return Pagina.de(jdbc.sql("select id, cnpj, nome from tarifacao.transportadora" + corte + " order by nome, id limit :limite")
                .param("depois", depoisDe).param("limite", limite.comSobra()).query(Transportadora.class).list(), limite, Transportadora::id);
    }

    @Override
    public Optional<Transportadora> buscar(long id) {
        return jdbc.sql("select id, cnpj, nome from tarifacao.transportadora where id = ?").param(id)
                .query(Transportadora.class).optional();
    }

    @Override
    public boolean travar(long id) {
        return jdbc.sql("select id from tarifacao.transportadora where id = ? for update").param(id).query(Long.class)
                .optional().isPresent();
    }

    @Override
    public long criar(String cnpj, String nome) {
        try {
            return jdbc.sql("insert into tarifacao.transportadora (cnpj, nome) values (?, ?) returning id").params(cnpj, nome)
                    .query(Long.class).single();
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("já existe transportadora com esse CNPJ", e);
        }
    }
}
