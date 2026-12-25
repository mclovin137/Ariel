package br.ariel;

import br.ariel.acesso.actor.BuscarClienteActor;
import br.ariel.acesso.actor.CriarClienteActor;
import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.integracao.Usuario;
import br.ariel.contratacao.actor.ContratarActor;
import br.ariel.contratacao.actor.CotarActor;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.contratacao.dto.CotacaoDTO;
import br.ariel.contratacao.dto.EmbarqueDTO;
import br.ariel.contratacao.dto.NovaContratacaoDTO;
import br.ariel.contratacao.dto.NovaCotacaoDTO;
import br.ariel.tarifacao.actor.CriarRascunhoActor;
import br.ariel.tarifacao.actor.CriarTransportadoraActor;
import br.ariel.tarifacao.actor.PublicarTabelaActor;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.Condicoes;
import br.ariel.tarifacao.dominio.FaixaPeso;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.Rota;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Dados sintéticos para os testes integrados. */
@Component
public class Cenario {

    private static final AtomicLong SEQUENCIA = new AtomicLong();

    private final CriarTransportadoraActor criarTransportadora;
    private final CriarRascunhoActor criarRascunho;
    private final PublicarTabelaActor publicar;
    private final CriarClienteActor criarCliente;
    private final BuscarClienteActor clientes;
    private final CotarActor cotar;
    private final ContratarActor contratar;

    Cenario(CriarTransportadoraActor criarTransportadora, CriarRascunhoActor criarRascunho, PublicarTabelaActor publicar,
            CriarClienteActor criarCliente, BuscarClienteActor clientes, CotarActor cotar, ContratarActor contratar) {
        this.criarTransportadora = criarTransportadora;
        this.criarRascunho = criarRascunho;
        this.publicar = publicar;
        this.criarCliente = criarCliente;
        this.clientes = clientes;
        this.cotar = cotar;
        this.contratar = contratar;
    }

    /** CNPJ alfanumérico, como os emitidos desde julho de 2026. */
    private static String cnpj() {
        return "AB%010d99".formatted(SEQUENCIA.incrementAndGet());
    }

    public long cliente(String nome) {
        return criarCliente.executar(cnpj(), nome);
    }

    /** Transportadora com uma faixa única e tabela publicada desde ontem. */
    public long transportadora(String nome, Rota rota, long centavosPorKg, int prazo) {
        long id = criarTransportadora.executar(cnpj(), nome);
        publicar.executar(criarRascunho.executar(id, rota, LocalDate.now(Calendario.FUSO).minusDays(1),
                new Condicoes(1_000, 30, 15, 450, 0, prazo),
                new FaixasPeso(List.of(new FaixaPeso(0, null, centavosPorKg)))));
        return id;
    }

    /** Nota emitida pelo próprio cliente. */
    public NotaFiscal nota(long clienteId) {
        return new NotaFiscal(clientes.executar(clienteId).orElseThrow().cnpj(), 1, SEQUENCIA.incrementAndGet());
    }

    public EmbarqueDTO embarque(long clienteId, Rota rota, NotaFiscal nota) {
        entrarComo(clienteId);
        try {
            var cotacao = cotar(rota, 100, 100_000);
            return contratar(cotacao, cotacao.opcoes().getFirst().transportadoraId(), List.of(nota));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /** Cotação do cliente que estiver na sessão. */
    public CotacaoDTO cotar(Rota rota, long pesoKg, long valorNotaCentavos) {
        return cotar.executar(new NovaCotacaoDTO(null, rota.ufOrigem(), rota.ufDestino(), pesoKg, 0, valorNotaCentavos, null));
    }

    public EmbarqueDTO contratar(CotacaoDTO cotacao, long transportadoraId, List<NotaFiscal> notas) {
        return contratar.executar(new NovaContratacaoDTO(cotacao.id(), transportadoraId, null, notas.stream()
                .map(n -> new NovaContratacaoDTO.NotaDTO(n.cnpjEmissor(), n.serie(), n.numero())).toList())).orElseThrow();
    }

    public static void entrarComo(long clienteId) {
        var usuario = new Usuario(2, "cliente@ariel.test", "x", Papel.CLIENTE, clienteId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
    }
}
