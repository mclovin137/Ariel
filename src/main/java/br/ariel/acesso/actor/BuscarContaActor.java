package br.ariel.acesso.actor;

import br.ariel.acesso.dao.ContaDAO;
import br.ariel.acesso.dominio.Conta;
import br.ariel.acesso.service.ContaService;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BuscarContaActor {

    private final ContaDAO contas;
    private final ContaService service;

    BuscarContaActor(ContaDAO contas, ContaService service) {
        this.contas = contas;
        this.service = service;
    }

    public Optional<Conta> executar(String email) {
        return contas.buscar(service.normalizar(email));
    }
}
