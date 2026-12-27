package br.ariel.tarifacao.actor;

import br.ariel.comum.builder.PaginaBuilder;
import br.ariel.comum.dominio.CursorNumerico;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dto.PaginaDTO;
import br.ariel.tarifacao.builder.TabelaBuilder;
import br.ariel.tarifacao.dao.ITabelaFreteDAO;
import br.ariel.tarifacao.dto.ResumoDaTabelaDTO;
import org.springframework.stereotype.Component;

@Component
public class ListarTabelasActor {

    private final ITabelaFreteDAO tabelas;
    private final TabelaBuilder builder;

    ListarTabelasActor(ITabelaFreteDAO tabelas, TabelaBuilder builder) {
        this.tabelas = tabelas;
        this.builder = builder;
    }

    public PaginaDTO<ResumoDaTabelaDTO> executar(String cursor, Integer limite) {
        return PaginaBuilder.resposta(tabelas.resumos(CursorNumerico.ler(cursor), Limite.de(limite)), builder::resposta);
    }
}
