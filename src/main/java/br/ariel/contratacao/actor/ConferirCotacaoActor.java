package br.ariel.contratacao.actor;

import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dto.ConferenciaDTO;
import br.ariel.tarifacao.actor.BuscarTabelaActor;
import br.ariel.tarifacao.dominio.CalculadoraFrete;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Refaz a conta de cada opção. Existe uma só regra; ao criar a segunda, escolha pela {@code versaoRegra}. */
@Component
public class ConferirCotacaoActor {

    private final AcharCotacaoActor achar;
    private final BuscarTabelaActor tabelas;
    private final CalculadoraFrete calculadora = new CalculadoraFrete();

    ConferirCotacaoActor(AcharCotacaoActor achar, BuscarTabelaActor tabelas) {
        this.achar = achar;
        this.tabelas = tabelas;
    }

    public Optional<List<ConferenciaDTO>> executar(UUID cotacaoId) {
        return achar.executar(cotacaoId).map(c -> c.opcoes().stream()
                .map(o -> new ConferenciaDTO(o.transportadoraId(), o.totalCentavos(), recalcular(c, o))).toList());
    }

    private Long recalcular(Cotacao cotacao, Cotacao.Opcao opcao) {
        if (opcao.tabelaId() == null) {
            return null;
        }
        return tabelas.executar(opcao.tabelaId()).map(t -> calculadora.calcular(cotacao.carga(), t).totalCentavos())
                .orElse(null);
    }
}
