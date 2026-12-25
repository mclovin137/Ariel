package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.TransportadoraDAO;
import org.springframework.stereotype.Component;

@Component
public class CriarTransportadoraActor {

    private final TransportadoraDAO transportadoras;

    CriarTransportadoraActor(TransportadoraDAO transportadoras) {
        this.transportadoras = transportadoras;
    }

    public long executar(String cnpj, String nome) {
        return transportadoras.criar(cnpj, nome);
    }
}
