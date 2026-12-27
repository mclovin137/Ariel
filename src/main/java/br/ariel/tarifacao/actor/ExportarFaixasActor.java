package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.builder.FaixasCsvBuilder;
import br.ariel.tarifacao.dao.ITabelaFreteDAO;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ExportarFaixasActor {

    private final ITabelaFreteDAO tabelas;

    ExportarFaixasActor(ITabelaFreteDAO tabelas) {
        this.tabelas = tabelas;
    }

    public Optional<String> executar(long tabelaId) {
        return tabelas.porId(tabelaId).map(t -> FaixasCsvBuilder.exportar(t.faixas()));
    }
}
