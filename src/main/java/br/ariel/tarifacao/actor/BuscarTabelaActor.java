package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.ITabelaFreteDAO;
import br.ariel.tarifacao.dominio.TabelaFrete;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Usado também pela contratação, para refazer a conta de uma cotação antiga. */
@Component
public class BuscarTabelaActor {

    private final ITabelaFreteDAO tabelas;

    BuscarTabelaActor(ITabelaFreteDAO tabelas) {
        this.tabelas = tabelas;
    }

    public Optional<TabelaFrete> executar(long id) {
        return tabelas.porId(id);
    }
}
