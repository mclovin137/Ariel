package br.ariel.acesso.integracao;

import br.ariel.acesso.dominio.Papel;
import java.io.Serial;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Usuário autenticado. {@code clienteId} é nulo para operadores. */
public final class Usuario implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final long id;
    private final String email;
    private final Papel papel;
    private final Long clienteId;
    private String senhaHash;

    public Usuario(long id, String email, String senhaHash, Papel papel, Long clienteId) {
        this.id = id;
        this.email = email;
        this.senhaHash = senhaHash;
        this.papel = papel;
        this.clienteId = clienteId;
    }

    public long id() {
        return id;
    }

    public Papel papel() {
        return papel;
    }

    public Long clienteId() {
        return clienteId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + papel));
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public void eraseCredentials() {
        senhaHash = null;
    }
}
