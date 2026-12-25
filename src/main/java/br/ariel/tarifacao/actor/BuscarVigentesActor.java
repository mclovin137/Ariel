package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.TabelaFreteDAO;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.TabelaVigente;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

/** Tabelas publicadas que valem para a rota no dia. */
@Component
public class BuscarVigentesActor {

    private final TabelaFreteDAO tabelas;

    BuscarVigentesActor(TabelaFreteDAO tabelas) {
        this.tabelas = tabelas;
    }

    public List<TabelaVigente> executar(Rota rota, LocalDate dia) {
        return tabelas.vigentes(rota, dia);
    }
}
