package br.ariel.contratacao;

import br.ariel.tarifacao.actor.BuscarVigentesActor;
import br.ariel.tarifacao.dominio.CalculadoraFrete;
import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class TabelasProprias implements FonteDeOfertas {

    private final BuscarVigentesActor vigentes;
    private final CalculadoraFrete calculadora = new CalculadoraFrete();

    TabelasProprias(BuscarVigentesActor vigentes) {
        this.vigentes = vigentes;
    }

    @Override
    public String nome() {
        return "tabelas próprias";
    }

    @Override
    public Duration prazo() {
        return Duration.ofMillis(250);
    }

    @Override
    public List<Proposta> consultar(Pedido pedido) {
        return vigentes.executar(pedido.rota(), pedido.dia()).stream()
                .map(v -> Proposta.deTabela(v.transportadora(), calculadora.calcular(pedido.carga(), v.tabela())))
                .toList();
    }
}
