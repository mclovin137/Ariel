package br.ariel.tarifacao;

import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.TabelaFrete;
import br.ariel.tarifacao.dominio.TabelaPublicada;
import br.ariel.tarifacao.dominio.Transportadora;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** API do módulo: cadastro, publicação e consulta das tabelas de frete. */
@Service
public class Tarifacao {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    /** Condições comerciais de uma tabela nova. */
    public record Condicoes(long freteMinimoCentavos, int adValoremBp, int grisBp, long pedagio100kgCentavos,
                            long tdeCentavos, int prazoDiasUteis) {
    }

    public record TabelaVigente(Transportadora transportadora, TabelaFrete tabela) {
    }

    public record Resumo(long id, String transportadora, String ufOrigem, String ufDestino, int versao,
                         LocalDate inicio, LocalDate fim, boolean publicada) {
    }

    private final Tabelas tabelas;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio = Clock.system(FUSO);

    Tarifacao(Tabelas tabelas, ApplicationEventPublisher eventos) {
        this.tabelas = tabelas;
        this.eventos = eventos;
    }

    public List<Transportadora> transportadoras() {
        return tabelas.transportadoras();
    }

    public Optional<Transportadora> transportadora(long id) {
        return tabelas.transportadora(id);
    }

    public long criarTransportadora(String cnpj, String nome) {
        try {
            return tabelas.criarTransportadora(cnpj, nome);
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("já existe transportadora com esse CNPJ", e);
        }
    }

    public List<Resumo> tabelas() {
        return tabelas.resumos();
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
        new TabelaFrete(0, 1, faixas, condicoes.freteMinimoCentavos(), condicoes.adValoremBp(), condicoes.grisBp(),
                condicoes.pedagio100kgCentavos(), condicoes.tdeCentavos(), condicoes.prazoDiasUteis());
        if (tabelas.travarTransportadora(transportadoraId).isEmpty()) {
            throw new IllegalArgumentException("transportadora não encontrada");
        }
        return tabelas.criar(transportadoraId, rota, inicio, condicoes, faixas);
    }

    /**
     * Publica um rascunho e encerra, na mesma transação, a vigência da versão anterior. Só vale a partir de
     * amanhã quando já existe preço para hoje.
     */
    @Transactional
    public void publicar(long tabelaId) {
        var rascunho = tabelas.rascunho(tabelaId)
                .orElseThrow(() -> new IllegalStateException("a tabela não existe ou já foi publicada"));
        tabelas.travarTransportadora(rascunho.transportadoraId());
        var conflitos = tabelas.publicadasAPartirDe(rascunho);
        if (conflitos.stream().anyMatch(inicio -> !inicio.isBefore(rascunho.inicio()))) {
            throw new IllegalStateException("já existe versão publicada com início em " + conflitos.getLast()
                    + " ou depois; escolha um início posterior");
        }
        if (!conflitos.isEmpty() && !rascunho.inicio().isAfter(LocalDate.now(relogio))) {
            throw new IllegalStateException("já existe preço para " + rascunho.inicio()
                    + "; a nova versão só pode valer a partir de amanhã");
        }
        tabelas.encerrarAnterior(rascunho);
        tabelas.marcarPublicada(tabelaId);
        eventos.publishEvent(new TabelaPublicada(tabelaId, rascunho.transportadoraId(), rascunho.rota(),
                rascunho.versao(), rascunho.inicio()));
    }
}
