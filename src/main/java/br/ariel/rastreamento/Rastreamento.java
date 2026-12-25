package br.ariel.rastreamento;

import br.ariel.contratacao.actor.AcharEmbarqueActor;
import br.ariel.contratacao.actor.LocalizarEmbarqueActor;
import br.ariel.contratacao.actor.RegistrarDesfechoActor;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.EmbarqueCriado;
import br.ariel.contratacao.dominio.NotaFiscal;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** API do módulo: registra fatos informados pelas transportadoras e mostra a situação do embarque. */
@Service
public class Rastreamento {

    public enum Canal {
        WEBHOOK, OCOREN
    }

    public enum Resultado {
        ACEITO, REPETIDO, REVISAO
    }

    public record LinhaDoTempo(SituacaoEmbarque situacao, List<?> ocorrencias) {
    }

    private final Registros registros;
    private final AcharEmbarqueActor achar;
    private final LocalizarEmbarqueActor localizar;
    private final RegistrarDesfechoActor desfecho;
    private final ApplicationEventPublisher eventos;
    private final MeterRegistry metricas;

    Rastreamento(Registros registros, AcharEmbarqueActor achar, LocalizarEmbarqueActor localizar,
                 RegistrarDesfechoActor desfecho, ApplicationEventPublisher eventos, MeterRegistry metricas) {
        this.registros = registros;
        this.achar = achar;
        this.localizar = localizar;
        this.desfecho = desfecho;
        this.eventos = eventos;
        this.metricas = metricas;
    }

    @ApplicationModuleListener
    void aoContratar(EmbarqueCriado e) {
        registros.iniciar(e.embarqueId());
    }

    /** Grava o que chegou em transação própria: um erro depois disso não apaga o recebimento. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public long receber(Canal canal, long transportadoraId, String conteudo) {
        // O PostgreSQL não aceita o caractere nulo em texto.
        return registros.receber(canal.name(), transportadoraId, conteudo.replace('\0', '\uFFFD'));
    }

    @Transactional
    public Resultado registrarPorChave(long recebimentoId, long transportadoraId, String chaveCte, Ocorrencia o) {
        return registrar(recebimentoId, transportadoraId, localizar.porChave(chaveCte), o);
    }

    @Transactional
    public Resultado registrarPorNota(long recebimentoId, long transportadoraId, NotaFiscal nota, Ocorrencia o) {
        return registrar(recebimentoId, transportadoraId, localizar.porNota(nota), o);
    }

    @Transactional
    public Resultado mandarParaRevisao(long recebimentoId, String motivo) {
        return concluir(recebimentoId, Resultado.REVISAO, motivo);
    }

    private Resultado registrar(long recebimentoId, long transportadoraId, Optional<Embarque> encontrado, Ocorrencia o) {
        // Embarque de outra transportadora recebe o mesmo tratamento de embarque inexistente.
        var embarque = encontrado.filter(e -> e.transportadoraId() == transportadoraId).orElse(null);
        if (embarque == null) {
            return concluir(recebimentoId, Resultado.REVISAO, "embarque não encontrado para esta transportadora");
        }
        registros.iniciar(embarque.id());
        var antes = registros.travar(embarque.id());
        if (!registros.gravar(embarque.id(), embarque.chaveCte(), o, recebimentoId)) {
            return concluir(recebimentoId, Resultado.REPETIDO, null);
        }
        var depois = antes.aplicar(o);
        registros.atualizar(embarque.id(), depois);
        var codigo = CodigoOcorrencia.de(o.codigo());
        if (codigo.isEmpty()) {
            return concluir(recebimentoId, Resultado.REVISAO, "código de ocorrência desconhecido: " + o.codigo());
        }
        if (!depois.equals(antes)) {
            eventos.publishEvent(new EmbarqueMudouDeEstado(UUID.randomUUID(), embarque.id(), embarque.clienteId(),
                    embarque.chaveCte(), codigo.get(), o.em()));
        }
        if (depois.estado() == EstadoEmbarque.ENTREGUE) {
            desfecho.executar(embarque.id(), !depois.atraso());
        }
        return concluir(recebimentoId, Resultado.ACEITO, null);
    }

    private Resultado concluir(long recebimentoId, Resultado resultado, String motivo) {
        registros.concluir(recebimentoId, resultado, motivo);
        metricas.counter("ariel.ocorrencias", "resultado", resultado.name()).increment();
        return resultado;
    }

    /** Vazio também para embarque de outro cliente. */
    public Optional<LinhaDoTempo> linhaDoTempo(long embarqueId) {
        return achar.executar(embarqueId)
                .map(e -> new LinhaDoTempo(registros.situacao(e.id()), registros.linhaDoTempo(e.id())));
    }

    List<Registros.EmRevisao> emRevisao() {
        return registros.emRevisao();
    }
}
