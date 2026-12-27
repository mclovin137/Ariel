package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.ITabelaFreteDAO;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.TabelaVigente;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Tabelas publicadas que valem para a rota no dia. */
@Component
public class BuscarVigentesActor {

    private final ITabelaFreteDAO tabelas;

    BuscarVigentesActor(ITabelaFreteDAO tabelas) {
        this.tabelas = tabelas;
    }

    public List<TabelaVigente> executar(Rota rota, LocalDate dia) {
        return tabelas.vigentes(rota, dia);
    }
}
