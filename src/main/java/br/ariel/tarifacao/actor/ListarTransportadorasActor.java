package br.ariel.tarifacao.actor;

import br.ariel.comum.builder.PaginaBuilder;
import br.ariel.comum.dominio.CursorNumerico;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dto.PaginaDTO;
import br.ariel.tarifacao.builder.TabelaBuilder;
import br.ariel.tarifacao.dao.ITransportadoraDAO;
import br.ariel.tarifacao.dto.TransportadoraDTO;
import org.springframework.stereotype.Component;

@Component
public class ListarTransportadorasActor {

    private final ITransportadoraDAO transportadoras;
    private final TabelaBuilder builder;

    ListarTransportadorasActor(ITransportadoraDAO transportadoras, TabelaBuilder builder) {
        this.transportadoras = transportadoras;
        this.builder = builder;
    }

    public PaginaDTO<TransportadoraDTO> executar(String cursor, Integer limite) {
        return PaginaBuilder.resposta(transportadoras.listar(CursorNumerico.ler(cursor), Limite.de(limite)), builder::resposta);
    }
}
