package br.ariel.acesso.dao;

import br.ariel.acesso.dominio.Conta;
import br.ariel.acesso.dominio.Papel;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class ContaDAO implements IContaDAO {

    private final JdbcClient jdbc;

    ContaDAO(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long criar(String email, String senhaHash, Papel papel, Long clienteId) {
        return jdbc.sql("""
                insert into acesso.usuario (email, senha_hash, papel, cliente_id) values (?, ?, ?, ?) returning id""")
                .params(email, senhaHash, papel.name(), clienteId).query(Long.class).single();
    }

    @Override
    public boolean nenhuma() {
        return jdbc.sql("select not exists (select from acesso.usuario)").query(Boolean.class).single();
    }

    @Override
    public Optional<Conta> buscar(String email) {
        return jdbc.sql("select id, email, senha_hash, papel, cliente_id from acesso.usuario where email = ?").param(email)
                .query((rs, i) -> new Conta(rs.getLong("id"), rs.getString("email"), rs.getString("senha_hash"),
                        Papel.valueOf(rs.getString("papel")), rs.getObject("cliente_id", Long.class))).optional();
    }
}
