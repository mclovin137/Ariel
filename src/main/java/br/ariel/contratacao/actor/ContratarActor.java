package br.ariel.contratacao.actor;

import br.ariel.acesso.actor.BuscarClienteActor;
import br.ariel.acesso.integracao.Identidade;
import br.ariel.contratacao.builder.EmbarqueBuilder;
import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.DiasUteis;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.EmbarqueCriado;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.contratacao.dto.EmbarqueDTO;
import br.ariel.contratacao.dto.NovaContratacaoDTO;
import br.ariel.contratacao.integracao.IEmissorCte;
import br.ariel.contratacao.service.ContratacaoService;
import br.ariel.tarifacao.actor.BuscarTransportadoraActor;
import br.ariel.tarifacao.dominio.Calendario;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Contrata uma opção da cotação: emite o CT-e, grava o embarque e avisa os outros módulos. */
@Component
public class ContratarActor {

    private final AcharCotacaoActor cotacoes;
    private final ContratacaoService service;
    private final EmbarqueBuilder builder;
    private final IEmbarqueDAO embarques;
    private final IEmissorCte emissor;
    private final BuscarTransportadoraActor transportadoras;
    private final BuscarClienteActor clientes;
    private final Identidade identidade;
    private final ApplicationEventPublisher eventos;

    ContratarActor(AcharCotacaoActor cotacoes, ContratacaoService service, EmbarqueBuilder builder, IEmbarqueDAO embarques,
                   IEmissorCte emissor, BuscarTransportadoraActor transportadoras, BuscarClienteActor clientes,
                   Identidade identidade, ApplicationEventPublisher eventos) {
        this.cotacoes = cotacoes;
        this.service = service;
        this.builder = builder;
        this.embarques = embarques;
        this.emissor = emissor;
        this.transportadoras = transportadoras;
        this.clientes = clientes;
        this.identidade = identidade;
        this.eventos = eventos;
    }

    /** Vazio quando a cotação não existe ou é de outro cliente. */
    @Transactional
    public Optional<EmbarqueDTO> executar(NovaContratacaoDTO nova) {
        var notas = builder.notas(nova.notas());
        return cotacoes.executar(nova.cotacaoId())
                .map(c -> contratar(c, nova.transportadoraId(), nova.justificativa(), notas)).map(builder::resposta);
    }

    private Embarque contratar(Cotacao cotacao, long transportadoraId, String justificativa, List<NotaFiscal> notas) {
        var opcao = service.escolher(cotacao, transportadoraId);
        String motivo = service.justificar(cotacao, opcao, justificativa);
        service.conferirValidade(cotacao, Instant.now());
        var tomador = clientes.executar(cotacao.clienteId()).orElseThrow();
        service.conferirNotas(notas, tomador, identidade.atual().papel());
        var agora = ZonedDateTime.now(Calendario.FUSO);
        var cte = emissor.emitir(builder.dadosDoCte(cotacao, opcao, transportadoras.executar(transportadoraId).orElseThrow(),
                tomador, embarques.proximoNumeroCte(), agora));
        long id = embarques.criar(cotacao, opcao, DiasUteis.somar(agora.toLocalDate(), opcao.prazoDiasUteis()), motivo, cte);
        notas.forEach(n -> embarques.vincularNota(id, n));
        eventos.publishEvent(new EmbarqueCriado(id, cte.chave().valor()));
        return embarques.buscar(id).orElseThrow();
    }
}
