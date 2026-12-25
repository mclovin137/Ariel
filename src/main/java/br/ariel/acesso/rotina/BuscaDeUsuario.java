package br.ariel.acesso.rotina;

import br.ariel.acesso.actor.BuscarContaActor;
import br.ariel.acesso.integracao.Usuario;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/** Entrada do Spring Security: o login pergunta por aqui de quem é o e-mail. */
@Component
class BuscaDeUsuario implements UserDetailsService {

    private final BuscarContaActor buscar;

    BuscaDeUsuario(BuscarContaActor buscar) {
        this.buscar = buscar;
    }

    @Override
    public Usuario loadUserByUsername(String email) {
        return buscar.executar(email).map(c -> new Usuario(c.id(), c.email(), c.senhaHash(), c.papel(), c.clienteId()))
                .orElseThrow(() -> new UsernameNotFoundException("usuário não encontrado"));
    }
}
