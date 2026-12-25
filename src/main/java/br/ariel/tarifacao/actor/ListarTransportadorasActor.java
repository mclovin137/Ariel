package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.builder.TabelaBuilder;
import br.ariel.tarifacao.dao.TransportadoraDAO;
import br.ariel.tarifacao.dto.TransportadoraDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ListarTransportadorasActor {

    private static final int LIMITE = 1_000;

    private final TransportadoraDAO transportadoras;
    private final TabelaBuilder builder;

    ListarTransportadorasActor(TransportadoraDAO transportadoras, TabelaBuilder builder) {
        this.transportadoras = transportadoras;
        this.builder = builder;
    }

    public List<TransportadoraDTO> executar() {
        return transportadoras.listar(LIMITE).stream().map(builder::resposta).toList();
    }
}
