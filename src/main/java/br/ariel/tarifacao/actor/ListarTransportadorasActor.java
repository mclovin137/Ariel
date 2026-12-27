package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.builder.TabelaBuilder;
import br.ariel.tarifacao.dao.ITransportadoraDAO;
import br.ariel.tarifacao.dto.TransportadoraDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ListarTransportadorasActor {

    private static final int LIMITE = 1_000;

    private final ITransportadoraDAO transportadoras;
    private final TabelaBuilder builder;

    ListarTransportadorasActor(ITransportadoraDAO transportadoras, TabelaBuilder builder) {
        this.transportadoras = transportadoras;
        this.builder = builder;
    }

    public List<TransportadoraDTO> executar() {
        return transportadoras.listar(LIMITE).stream().map(builder::resposta).toList();
    }
}
