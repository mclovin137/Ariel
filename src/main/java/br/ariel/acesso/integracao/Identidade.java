package br.ariel.acesso.integracao;

import br.ariel.acesso.dominio.Papel;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Quem faz a requisição e o que pode ver. */
@Component
public class Identidade {

    public Usuario atual() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null && autenticacao.getPrincipal() instanceof Usuario usuario) {
            return usuario;
        }
        throw new IllegalStateException("requisição sem usuário autenticado");
    }

    public boolean podeVer(long clienteId) {
        var usuario = atual();
        return usuario.papel() == Papel.OPERADOR || usuario.clienteId() == clienteId;
    }

    /** Cliente em nome de quem agir: o próprio, ou o informado pelo operador. */
    public long clienteDaOperacao(Long informado) {
        var usuario = atual();
        if (usuario.papel() == Papel.CLIENTE) {
            return usuario.clienteId();
        }
        if (informado == null) {
            throw new IllegalArgumentException("informe o cliente");
        }
        return informado;
    }
}
