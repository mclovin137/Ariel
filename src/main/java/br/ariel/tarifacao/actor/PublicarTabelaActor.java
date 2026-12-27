package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.dao.ITabelaFreteDAO;
import br.ariel.tarifacao.dao.ITransportadoraDAO;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.TabelaPublicada;
import br.ariel.tarifacao.service.PublicacaoService;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Publica um rascunho e encerra, na mesma transação, a vigência da versão anterior. */
@Component
public class PublicarTabelaActor {

    private final ITabelaFreteDAO tabelas;
    private final ITransportadoraDAO transportadoras;
    private final PublicacaoService service;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio = Clock.system(Calendario.FUSO);

    PublicarTabelaActor(ITabelaFreteDAO tabelas, ITransportadoraDAO transportadoras, PublicacaoService service,
                        ApplicationEventPublisher eventos) {
        this.tabelas = tabelas;
        this.transportadoras = transportadoras;
        this.service = service;
        this.eventos = eventos;
    }

    @Transactional
    public void executar(long tabelaId) {
        var rascunho = tabelas.travarRascunho(tabelaId)
                .orElseThrow(() -> new IllegalStateException("a tabela não existe ou já foi publicada"));
        transportadoras.travar(rascunho.transportadoraId());
        service.conferir(rascunho, tabelas.publicadasAPartirDe(rascunho), LocalDate.now(relogio));
        tabelas.encerrarAnterior(rascunho);
        tabelas.marcarPublicada(tabelaId);
        eventos.publishEvent(new TabelaPublicada(tabelaId, rascunho.transportadoraId(), rascunho.rota(), rascunho.versao(),
                rascunho.inicio()));
    }
}
