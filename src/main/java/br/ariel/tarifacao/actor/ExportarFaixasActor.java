package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.builder.FaixasCsvBuilder;
import br.ariel.tarifacao.dao.TabelaFreteDAO;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ExportarFaixasActor {

    private final TabelaFreteDAO tabelas;

    ExportarFaixasActor(TabelaFreteDAO tabelas) {
        this.tabelas = tabelas;
    }

    public Optional<String> executar(long tabelaId) {
        return tabelas.porId(tabelaId).map(t -> FaixasCsvBuilder.exportar(t.faixas()));
    }
}
