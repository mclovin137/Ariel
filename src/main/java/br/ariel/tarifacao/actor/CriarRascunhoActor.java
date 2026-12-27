package br.ariel.tarifacao.actor;

import br.ariel.tarifacao.builder.FaixasCsvBuilder;
import br.ariel.tarifacao.builder.TabelaBuilder;
import br.ariel.tarifacao.dao.ITabelaFreteDAO;
import br.ariel.tarifacao.dao.ITransportadoraDAO;
import br.ariel.tarifacao.dominio.Condicoes;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dto.NovaTabelaDTO;
import java.time.LocalDate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CriarRascunhoActor {

    private final ITabelaFreteDAO tabelas;
    private final ITransportadoraDAO transportadoras;
    private final TabelaBuilder builder;

    CriarRascunhoActor(ITabelaFreteDAO tabelas, ITransportadoraDAO transportadoras, TabelaBuilder builder) {
        this.tabelas = tabelas;
        this.transportadoras = transportadoras;
        this.builder = builder;
    }

    @Transactional
    public long executar(NovaTabelaDTO nova) {
        return executar(nova.transportadoraId(), new Rota(nova.ufOrigem(), nova.ufDestino()), nova.inicio(),
                builder.condicoes(nova.condicoes()), FaixasCsvBuilder.importar(nova.faixasCsv()));
    }

    @Transactional
    public long executar(long transportadoraId, Rota rota, LocalDate inicio, Condicoes condicoes, FaixasPeso faixas) {
        var tabela = builder.tabela(condicoes, faixas);
        if (!transportadoras.travar(transportadoraId)) {
            throw new IllegalArgumentException("transportadora não encontrada");
        }
        return tabelas.criar(transportadoraId, rota, inicio, tabela);
    }
}
