package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.ITransportadoraDAO;
import org.springframework.stereotype.Component;

@Component
public class CriarTransportadoraActor {

    private final ITransportadoraDAO transportadoras;

    CriarTransportadoraActor(ITransportadoraDAO transportadoras) {
        this.transportadoras = transportadoras;
    }

    public long executar(String cnpj, String nome) {
        return transportadoras.criar(cnpj, nome);
    }
}
