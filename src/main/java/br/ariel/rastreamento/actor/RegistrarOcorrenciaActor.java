package br.ariel.rastreamento.actor;

import br.ariel.contratacao.actor.LocalizarEmbarqueActor;
import br.ariel.contratacao.actor.RegistrarDesfechoActor;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.rastreamento.dao.IOcorrenciaDAO;
import br.ariel.rastreamento.dao.ISituacaoDAO;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado;
import br.ariel.rastreamento.dominio.EstadoEmbarque;
import br.ariel.rastreamento.dominio.Ocorrencia;
import br.ariel.rastreamento.dominio.Resultado;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Aplica um fato ao embarque, numa transação. A situação só avança, em qualquer ordem de chegada. */
@Component
public class RegistrarOcorrenciaActor {

    private final LocalizarEmbarqueActor embarques;
    private final RegistrarDesfechoActor desfecho;
    private final ConcluirRecebimentoActor concluir;
    private final ISituacaoDAO situacoes;
    private final IOcorrenciaDAO ocorrencias;
    private final ApplicationEventPublisher eventos;

    RegistrarOcorrenciaActor(LocalizarEmbarqueActor embarques, RegistrarDesfechoActor desfecho,
                             ConcluirRecebimentoActor concluir, ISituacaoDAO situacoes, IOcorrenciaDAO ocorrencias,
                             ApplicationEventPublisher eventos) {
        this.embarques = embarques;
        this.desfecho = desfecho;
        this.concluir = concluir;
        this.situacoes = situacoes;
        this.ocorrencias = ocorrencias;
        this.eventos = eventos;
    }

    @Transactional
    public Resultado porChave(long recebimentoId, long transportadoraId, String chaveCte, Ocorrencia o) {
        return registrar(recebimentoId, transportadoraId, embarques.porChave(chaveCte), o);
    }

    @Transactional
    public Resultado porNota(long recebimentoId, long transportadoraId, NotaFiscal nota, Ocorrencia o) {
        return registrar(recebimentoId, transportadoraId, embarques.porNota(nota), o);
    }

    private Resultado registrar(long recebimentoId, long transportadoraId, Optional<Embarque> encontrado, Ocorrencia o) {
        // Embarque de outra transportadora recebe o mesmo tratamento de embarque inexistente.
        var embarque = encontrado.filter(e -> e.transportadoraId() == transportadoraId).orElse(null);
        if (embarque == null) {
            return concluir.executar(recebimentoId, Resultado.REVISAO, "embarque não encontrado para esta transportadora");
        }
        situacoes.iniciar(embarque.id());
        var antes = situacoes.travar(embarque.id());
        if (!ocorrencias.gravar(embarque.id(), embarque.chaveCte(), o, recebimentoId)) {
            return concluir.executar(recebimentoId, Resultado.REPETIDO, null);
        }
        var depois = antes.aplicar(o);
        situacoes.atualizar(embarque.id(), depois);
        var codigo = CodigoOcorrencia.de(o.codigo());
        if (codigo.isEmpty()) {
            return concluir.executar(recebimentoId, Resultado.REVISAO, "código de ocorrência desconhecido: " + o.codigo());
        }
        if (!depois.equals(antes)) {
            eventos.publishEvent(new EmbarqueMudouDeEstado(UUID.randomUUID(), embarque.id(), embarque.clienteId(),
                    embarque.chaveCte(), codigo.get(), o.em()));
        }
        if (depois.estado() == EstadoEmbarque.ENTREGUE) {
            desfecho.executar(embarque.id(), !depois.atraso());
        }
        return concluir.executar(recebimentoId, Resultado.ACEITO, null);
    }
}
