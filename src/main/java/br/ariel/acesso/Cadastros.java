package br.ariel.acesso;

import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.integracao.Usuario;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Clientes e usuários. */
@Service
public class Cadastros implements UserDetailsService {

    public record Cliente(long id, String cnpj, String nome) {
    }

    private static final int SENHA_MINIMA = 12;

    private final JdbcClient jdbc;
    private final PasswordEncoder senhas;

    Cadastros(JdbcClient jdbc, PasswordEncoder senhas) {
        this.jdbc = jdbc;
        this.senhas = senhas;
    }

    public List<Cliente> clientes() {
        return jdbc.sql("select id, cnpj, nome from acesso.cliente order by nome").query(Cliente.class).list();
    }

    public Optional<Cliente> cliente(long id) {
        return jdbc.sql("select id, cnpj, nome from acesso.cliente where id = ?").param(id)
                .query(Cliente.class).optional();
    }

    public long criarCliente(String cnpj, String nome) {
        return jdbc.sql("insert into acesso.cliente (cnpj, nome) values (?, ?) returning id")
                .params(cnpj, nome).query(Long.class).single();
    }

    public long criarUsuario(String email, String senha, Papel papel, Long clienteId) {
        if (senha.length() < SENHA_MINIMA) {
            throw new IllegalArgumentException("a senha precisa de ao menos " + SENHA_MINIMA + " caracteres");
        }
        return jdbc.sql("""
                insert into acesso.usuario (email, senha_hash, papel, cliente_id) values (?, ?, ?, ?) returning id""")
                .params(normalizar(email), senhas.encode(senha), papel.name(), clienteId).query(Long.class).single();
    }

    boolean semUsuarios() {
        return jdbc.sql("select not exists (select from acesso.usuario)").query(Boolean.class).single();
    }

    @Override
    public Usuario loadUserByUsername(String email) {
        return jdbc.sql("select id, email, senha_hash, papel, cliente_id from acesso.usuario where email = ?")
                .param(normalizar(email))
                .query((rs, i) -> new Usuario(rs.getLong("id"), rs.getString("email"), rs.getString("senha_hash"),
                        Papel.valueOf(rs.getString("papel")), rs.getObject("cliente_id", Long.class)))
                .optional().orElseThrow(() -> new UsernameNotFoundException("usuário não encontrado"));
    }

    private static String normalizar(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
