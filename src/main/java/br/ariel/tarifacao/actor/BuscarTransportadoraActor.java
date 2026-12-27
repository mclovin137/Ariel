package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.ITransportadoraDAO;
import br.ariel.tarifacao.dominio.Transportadora;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BuscarTransportadoraActor {

    private final ITransportadoraDAO transportadoras;

    BuscarTransportadoraActor(ITransportadoraDAO transportadoras) {
        this.transportadoras = transportadoras;
    }

    public Optional<Transportadora> executar(long id) {
        return transportadoras.buscar(id);
    }
}
