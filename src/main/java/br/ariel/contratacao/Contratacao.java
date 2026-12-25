package br.ariel.contratacao;

import br.ariel.acesso.actor.BuscarClienteActor;
import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.integracao.Identidade;
import br.ariel.contratacao.FonteDeOfertas.Pedido;
import br.ariel.contratacao.FonteDeOfertas.Proposta;
import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.DiasUteis;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.EmbarqueCriado;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.contratacao.dominio.Oferta;
import br.ariel.contratacao.dominio.Ranking;
import br.ariel.contratacao.dominio.Uf;
import br.ariel.tarifacao.actor.BuscarTabelaActor;
import br.ariel.tarifacao.actor.BuscarTransportadoraActor;
import br.ariel.tarifacao.dominio.CalculadoraFrete;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Rota;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** API do módulo: cotar, contratar e consultar embarques. Consultas de tela respeitam o cliente do usuário. */
@Service
public class Contratacao {

    /** Comparação entre o preço gravado e o recalculado hoje com a mesma tabela e a mesma regra. */
    public record Conferencia(long transportadoraId, long gravadoCentavos, Long recalculadoCentavos) {

        /** Falso quando o preço veio de API externa, que não dá para refazer aqui. */
        public boolean confere() {
            return recalculadoCentavos != null && recalculadoCentavos == gravadoCentavos;
        }
    }

    private static final Duration VALIDADE_COTACAO = Duration.ofDays(7);
    public static final Ranking.Pesos PESOS_PADRAO = new Ranking.Pesos(5, 3, 2);

    private final TabelasProprias proprias;
    private final ApisExternas externas;
    private final ConsultaParalela consulta;
    private final Contratos contratos;
    private final EmissorCte emissor;
    private final BuscarTransportadoraActor transportadoras;
    private final BuscarTabelaActor tabelas;
    private final BuscarClienteActor clientes;
    private final Identidade identidade;
    private final ApplicationEventPublisher eventos;
    private final MeterRegistry metricas;
    private final CalculadoraFrete calculadora = new CalculadoraFrete();

    Contratacao(TabelasProprias proprias, ApisExternas externas, ConsultaParalela consulta, Contratos contratos,
                EmissorCte emissor, BuscarTransportadoraActor transportadoras, BuscarTabelaActor tabelas,
                BuscarClienteActor clientes, Identidade identidade,
                ApplicationEventPublisher eventos, MeterRegistry metricas) {
        this.proprias = proprias;
        this.externas = externas;
        this.consulta = consulta;
        this.contratos = contratos;
        this.emissor = emissor;
        this.transportadoras = transportadoras;
        this.tabelas = tabelas;
        this.clientes = clientes;
        this.identidade = identidade;
        this.eventos = eventos;
        this.metricas = metricas;
    }

    /** Sem transação: não segura conexão do banco enquanto espera transportadoras. */
    public Cotacao cotar(Long clienteInformado, Rota rota, Carga carga, Ranking.Pesos pesos) {
        long clienteId = identidade.clienteDaOperacao(clienteInformado);
        if (identidade.atual().papel() == Papel.OPERADOR && clientes.executar(clienteId).isEmpty()) {
            throw new IllegalArgumentException("cliente não encontrado");
        }
        Uf.de(rota.ufOrigem());
        Uf.de(rota.ufDestino());
        var fontes = new ArrayList<FonteDeOfertas>(externas.fontes());
        fontes.addFirst(proprias);
        var resultado = consulta.consultar(fontes, new Pedido(rota, carga, LocalDate.now(Calendario.FUSO)));
        var cotacao = new Cotacao(UUID.randomUUID(), clienteId, rota, carga, ranquear(resultado.propostas(), pesos),
                resultado.semResposta(), CalculadoraFrete.VERSAO_REGRA, Instant.now().truncatedTo(ChronoUnit.MICROS));
        contratos.salvar(cotacao);
        metricas.counter("ariel.cotacoes", "completa", String.valueOf(cotacao.semResposta().isEmpty())).increment();
        return cotacao;
    }

    private List<Cotacao.Opcao> ranquear(List<Proposta> propostas, Ranking.Pesos pesos) {
        var desempenho = contratos.desempenho();
        var ofertas = new ArrayList<Oferta>();
        for (int i = 0; i < propostas.size(); i++) {
            var p = propostas.get(i);
            ofertas.add(new Oferta(p.transportadora().id(), p.totalCentavos(), p.prazoDiasUteis(),
                    desempenho.get(p.transportadora().id())));
        }
        return Ranking.ordenar(ofertas, pesos).stream().map(c -> {
            var p = propostas.get(ofertas.indexOf(c.oferta()));
            return new Cotacao.Opcao(p.transportadora().id(), p.transportadora().nome(), p.tabelaId(), p.versaoTabela(),
                    p.itens(), p.totalCentavos(), p.prazoDiasUteis(), c.oferta().desempenhoBp(), c.nota());
        }).toList();
    }

    public Optional<Cotacao> cotacao(UUID id) {
        return contratos.cotacao(id).filter(c -> identidade.podeVer(c.clienteId()));
    }

    /** Refaz a conta de cada opção. Existe uma só regra; ao criar a segunda, escolha pela {@code versaoRegra}. */
    public List<Conferencia> conferir(Cotacao cotacao) {
        return cotacao.opcoes().stream().map(o -> new Conferencia(o.transportadoraId(), o.totalCentavos(),
                o.tabelaId() == null ? null : tabelas.executar(o.tabelaId())
                        .map(t -> calculadora.calcular(cotacao.carga(), t).totalCentavos()).orElse(null))).toList();
    }

    @Transactional
    public Embarque contratar(Cotacao cotacao, long transportadoraId, String justificativa, List<NotaFiscal> notas) {
        var opcao = cotacao.opcoes().stream().filter(o -> o.transportadoraId() == transportadoraId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("a transportadora não está nesta cotação"));
        boolean recomendada = opcao.equals(cotacao.opcoes().getFirst());
        String motivo = justificativa == null || justificativa.isBlank() ? null : justificativa.strip();
        if (!recomendada && motivo == null) {
            throw new IllegalArgumentException("escolher outra transportadora exige justificativa");
        }
        if (cotacao.criadaEm().isBefore(Instant.now().minus(VALIDADE_COTACAO))) {
            throw new IllegalStateException("esta cotação venceu; cote de novo");
        }
        var tomador = clientes.executar(cotacao.clienteId()).orElseThrow();
        // Sem isto, um cliente registraria a nota de outro e receberia as ocorrências dela.
        if (identidade.atual().papel() == Papel.CLIENTE
                && !notas.stream().allMatch(n -> n.cnpjEmissor().equals(tomador.cnpj()))) {
            throw new IllegalArgumentException("a nota fiscal precisa ter sido emitida pelo seu CNPJ");
        }
        if (notas.isEmpty()) {
            throw new IllegalArgumentException("informe ao menos uma nota fiscal");
        }
        var agora = ZonedDateTime.now(Calendario.FUSO);
        var cte = emissor.emitir(new EmissorCte.Dados(transportadoras.executar(transportadoraId).orElseThrow(),
                tomador, Uf.de(cotacao.rota().ufOrigem()),
                Uf.de(cotacao.rota().ufDestino()), opcao.totalCentavos(), cotacao.carga().pesoTaxadoKg(),
                cotacao.carga().valorNotaCentavos(), contratos.proximoNumeroCte(), agora));
        long id;
        try {
            id = contratos.criarEmbarque(cotacao, opcao, DiasUteis.somar(agora.toLocalDate(), opcao.prazoDiasUteis()),
                    motivo, cte);
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("esta cotação já foi contratada", e);
        }
        try {
            notas.forEach(n -> contratos.vincularNota(id, n));
        } catch (DuplicateKeyException e) {
            throw new IllegalStateException("uma das notas fiscais já está em outro embarque", e);
        }
        eventos.publishEvent(new EmbarqueCriado(id, cte.chave().valor()));
        return contratos.embarque(id).orElseThrow();
    }

    /** Vazio também quando o embarque é de outro cliente: quem pergunta não fica sabendo que ele existe. */
    public Optional<Embarque> consultarEmbarque(long id) {
        return contratos.embarque(id).filter(e -> identidade.podeVer(e.clienteId()));
    }

    public List<Embarque> embarques() {
        return contratos.embarques(identidade.atual().clienteId());
    }

    /** Só embarques que o usuário pode ver; de outro cliente, a lista vem vazia. */
    public List<Embarque> buscar(String chaveCte, Long numeroNota) {
        if ((chaveCte == null) == (numeroNota == null)) {
            throw new IllegalArgumentException("informe a chave do CT-e ou o número da nota");
        }
        return chaveCte == null ? contratos.porNumeroDaNota(numeroNota, identidade.atual().clienteId())
                : contratos.porChave(chaveCte).filter(e -> identidade.podeVer(e.clienteId())).stream().toList();
    }

    public String xmlCte(Embarque embarque) {
        return contratos.xml(embarque.id());
    }

    /** Uso entre módulos, sem usuário: quem chama já autenticou a transportadora. */
    public Optional<Embarque> embarquePorChave(String chaveCte) {
        return contratos.porChave(chaveCte);
    }

    /** Uso entre módulos, sem usuário. */
    public Optional<Embarque> embarquePorNota(NotaFiscal nota) {
        return contratos.porNota(nota);
    }

    /** Alimenta o desempenho usado no ranking. */
    public void registrarDesfecho(long embarqueId, boolean noPrazo) {
        contratos.registrarDesfecho(embarqueId, noPrazo);
    }
}
