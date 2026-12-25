package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.TransportadoraDAO;
import br.ariel.tarifacao.dominio.Transportadora;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BuscarTransportadoraActor {

    private final TransportadoraDAO transportadoras;

    BuscarTransportadoraActor(TransportadoraDAO transportadoras) {
        this.transportadoras = transportadoras;
    }

    public Optional<Transportadora> executar(long id) {
        return transportadoras.buscar(id);
    }
}
