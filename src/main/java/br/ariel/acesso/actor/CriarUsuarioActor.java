package br.ariel.acesso.actor;

import br.ariel.acesso.dao.IContaDAO;
import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.service.ContaService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class CriarUsuarioActor {

    private final IContaDAO contas;
    private final ContaService service;
    private final PasswordEncoder senhas;

    CriarUsuarioActor(IContaDAO contas, ContaService service, PasswordEncoder senhas) {
        this.contas = contas;
        this.service = service;
        this.senhas = senhas;
    }

    public long executar(String email, String senha, Papel papel, Long clienteId) {
        service.conferirSenha(senha);
        service.conferirVinculo(papel, clienteId);
        return contas.criar(service.normalizar(email), senhas.encode(senha), papel, clienteId);
    }
}
