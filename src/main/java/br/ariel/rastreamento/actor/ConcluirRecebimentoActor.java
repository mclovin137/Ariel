package br.ariel.rastreamento.actor;

import br.ariel.rastreamento.dao.IRecebimentoDAO;
import br.ariel.rastreamento.dominio.Resultado;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Dá um desfecho ao que chegou e o conta na métrica. */
@Component
public class ConcluirRecebimentoActor {

    private final IRecebimentoDAO recebimentos;
    private final MeterRegistry metricas;

    ConcluirRecebimentoActor(IRecebimentoDAO recebimentos, MeterRegistry metricas) {
        this.recebimentos = recebimentos;
        this.metricas = metricas;
    }

    @Transactional
    public Resultado executar(long recebimentoId, Resultado resultado, String motivo) {
        recebimentos.concluir(recebimentoId, resultado, motivo);
        metricas.counter("ariel.ocorrencias", "resultado", resultado.name()).increment();
        return resultado;
    }
}
