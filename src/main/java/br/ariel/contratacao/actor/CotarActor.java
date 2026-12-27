package br.ariel.contratacao.actor;

import br.ariel.acesso.actor.BuscarClienteActor;
import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.integracao.Identidade;
import br.ariel.contratacao.builder.CotacaoBuilder;
import br.ariel.contratacao.dao.ICotacaoDAO;
import br.ariel.contratacao.dao.IEmbarqueDAO;
import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.PedidoDeOferta;
import br.ariel.contratacao.dominio.Ranking;
import br.ariel.contratacao.dominio.Uf;
import br.ariel.contratacao.dto.CotacaoDTO;
import br.ariel.contratacao.dto.NovaCotacaoDTO;
import br.ariel.contratacao.integracao.ApisExternas;
import br.ariel.contratacao.integracao.ConsultaParalela;
import br.ariel.contratacao.integracao.IFonteDeOfertas;
import br.ariel.contratacao.integracao.TabelasProprias;
import br.ariel.tarifacao.dominio.CalculadoraFrete;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Rota;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Pergunta o preço a todas as fontes e grava a resposta ordenada. */
@Component
public class CotarActor {

    private static final Ranking.Pesos PESOS_PADRAO = new Ranking.Pesos(5, 3, 2);

    private final TabelasProprias proprias;
    private final ApisExternas externas;
    private final ConsultaParalela consulta;
    private final ICotacaoDAO cotacoes;
    private final IEmbarqueDAO embarques;
    private final CotacaoBuilder builder;
    private final BuscarClienteActor clientes;
    private final Identidade identidade;
    private final MeterRegistry metricas;

    CotarActor(TabelasProprias proprias, ApisExternas externas, ConsultaParalela consulta, ICotacaoDAO cotacoes,
               IEmbarqueDAO embarques, CotacaoBuilder builder, BuscarClienteActor clientes, Identidade identidade,
               MeterRegistry metricas) {
        this.proprias = proprias;
        this.externas = externas;
        this.consulta = consulta;
        this.cotacoes = cotacoes;
        this.embarques = embarques;
        this.builder = builder;
        this.clientes = clientes;
        this.identidade = identidade;
        this.metricas = metricas;
    }

    /** Sem transação: não segura conexão do banco enquanto espera transportadoras. */
    public CotacaoDTO executar(NovaCotacaoDTO nova) {
        var rota = new Rota(nova.ufOrigem(), nova.ufDestino());
        var carga = new Carga(nova.pesoKg(), nova.cubagemDm3(), nova.valorNotaCentavos());
        var pesos = nova.pesos() == null ? PESOS_PADRAO
                : new Ranking.Pesos(nova.pesos().custo(), nova.pesos().prazo(), nova.pesos().desempenho());
        long clienteId = cliente(nova.clienteId());
        Uf.de(rota.ufOrigem());
        Uf.de(rota.ufDestino());
        var resultado = consulta.consultar(fontes(), new PedidoDeOferta(rota, carga, LocalDate.now(Calendario.FUSO)));
        var cotacao = new Cotacao(UUID.randomUUID(), clienteId, rota, carga,
                builder.opcoes(resultado.propostas(), embarques.desempenho(), pesos), resultado.semResposta(),
                CalculadoraFrete.VERSAO_REGRA, Instant.now().truncatedTo(ChronoUnit.MICROS));
        cotacoes.salvar(cotacao);
        metricas.counter("ariel.cotacoes", "completa", String.valueOf(cotacao.semResposta().isEmpty())).increment();
        return builder.resposta(cotacao);
    }

    private long cliente(Long informado) {
        long clienteId = identidade.clienteDaOperacao(informado);
        if (identidade.atual().papel() == Papel.OPERADOR && clientes.executar(clienteId).isEmpty()) {
            throw new IllegalArgumentException("cliente não encontrado");
        }
        return clienteId;
    }

    private List<IFonteDeOfertas> fontes() {
        var fontes = new ArrayList<IFonteDeOfertas>(externas.fontes());
        fontes.addFirst(proprias);
        return fontes;
    }
}
