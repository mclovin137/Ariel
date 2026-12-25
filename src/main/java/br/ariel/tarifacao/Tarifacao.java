package br.ariel.tarifacao;

import br.ariel.tarifacao.dao.TabelaFreteDAO;
import br.ariel.tarifacao.dao.TransportadoraDAO;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.Condicoes;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.ResumoDaTabela;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.TabelaFrete;
import br.ariel.tarifacao.dominio.TabelaPublicada;
import br.ariel.tarifacao.dominio.TabelaVigente;
import br.ariel.tarifacao.dominio.Transportadora;
import br.ariel.tarifacao.service.PublicacaoService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** API do módulo: cadastro, publicação e consulta das tabelas de frete. */
@Service
public class Tarifacao {

    private static final int LIMITE_TRANSPORTADORAS = 1_000;
    private static final int LIMITE_TABELAS = 500;

    private final TabelaFreteDAO tabelas;
    private final TransportadoraDAO transportadoras;
    private final PublicacaoService service;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio = Clock.system(Calendario.FUSO);

    Tarifacao(TabelaFreteDAO tabelas, TransportadoraDAO transportadoras, PublicacaoService service,
              ApplicationEventPublisher eventos) {
        this.transportadoras = transportadoras;
        this.service = service;
        this.tabelas = tabelas;
        this.eventos = eventos;
    }

    public List<Transportadora> transportadoras() {
        return transportadoras.listar(LIMITE_TRANSPORTADORAS);
    }

    public Optional<Transportadora> transportadora(long id) {
        return transportadoras.buscar(id);
    }

    public long criarTransportadora(String cnpj, String nome) {
        return transportadoras.criar(cnpj, nome);
    }

    public List<ResumoDaTabela> tabelas() {
        return tabelas.resumos(LIMITE_TABELAS);
    }

    public Optional<TabelaFrete> tabela(long id) {
        return tabelas.porId(id);
    }

    /** Tabelas publicadas que valem para a rota no dia. */
    public List<TabelaVigente> vigentes(Rota rota, LocalDate dia) {
        return tabelas.vigentes(rota, dia);
    }

    @Transactional
    public long criarRascunho(long transportadoraId, Rota rota, LocalDate inicio, Condicoes condicoes,
                              FaixasPeso faixas) {
        // Constrói o domínio antes de gravar: valida valores e faixas com mensagens claras.
        var tabela = new TabelaFrete(0, 1, faixas, condicoes.freteMinimoCentavos(), condicoes.adValoremBp(), condicoes.grisBp(),
                condicoes.pedagio100kgCentavos(), condicoes.tdeCentavos(), condicoes.prazoDiasUteis());
        if (!transportadoras.travar(transportadoraId)) {
            throw new IllegalArgumentException("transportadora não encontrada");
        }
        return tabelas.criar(transportadoraId, rota, inicio, tabela);
    }

    /**
     * Publica um rascunho e encerra, na mesma transação, a vigência da versão anterior. Só vale a partir de
     * amanhã quando já existe preço para hoje.
     */
    @Transactional
    public void publicar(long tabelaId) {
        var rascunho = tabelas.travarRascunho(tabelaId)
                .orElseThrow(() -> new IllegalStateException("a tabela não existe ou já foi publicada"));
        transportadoras.travar(rascunho.transportadoraId());
        service.conferir(rascunho, tabelas.publicadasAPartirDe(rascunho), LocalDate.now(relogio));
        tabelas.encerrarAnterior(rascunho);
        tabelas.marcarPublicada(tabelaId);
        eventos.publishEvent(new TabelaPublicada(tabelaId, rascunho.transportadoraId(), rascunho.rota(),
                rascunho.versao(), rascunho.inicio()));
    }
}
