package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.builder.TabelaBuilder;
import br.ariel.tarifacao.dao.ITabelaFreteDAO;
import br.ariel.tarifacao.dto.ResumoDaTabelaDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ListarTabelasActor {

    private static final int LIMITE = 500;

    private final ITabelaFreteDAO tabelas;
    private final TabelaBuilder builder;

    ListarTabelasActor(ITabelaFreteDAO tabelas, TabelaBuilder builder) {
        this.tabelas = tabelas;
        this.builder = builder;
    }

    public List<ResumoDaTabelaDTO> executar() {
        return tabelas.resumos(LIMITE).stream().map(builder::resposta).toList();
    }
}
