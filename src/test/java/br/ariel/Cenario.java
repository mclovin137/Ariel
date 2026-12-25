package br.ariel;

import br.ariel.acesso.Cadastros;
import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.integracao.Usuario;
import br.ariel.contratacao.Contratacao;
import br.ariel.contratacao.Embarque;
import br.ariel.contratacao.NotaFiscal;
import br.ariel.tarifacao.Carga;
import br.ariel.tarifacao.FaixaPeso;
import br.ariel.tarifacao.FaixasPeso;
import br.ariel.tarifacao.Rota;
import br.ariel.tarifacao.Tarifacao;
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

    private final Tarifacao tarifacao;
    private final Cadastros cadastros;
    private final Contratacao contratacao;

    Cenario(Tarifacao tarifacao, Cadastros cadastros, Contratacao contratacao) {
        this.tarifacao = tarifacao;
        this.cadastros = cadastros;
        this.contratacao = contratacao;
    }

    /** CNPJ alfanumérico, como os emitidos desde julho de 2026. */
    private static String cnpj() {
        return "AB%010d99".formatted(SEQUENCIA.incrementAndGet());
    }

    public long cliente(String nome) {
        return cadastros.criarCliente(cnpj(), nome);
    }

    /** Transportadora com uma faixa única e tabela publicada desde ontem. */
    public long transportadora(String nome, Rota rota, long centavosPorKg, int prazo) {
        long id = tarifacao.criarTransportadora(cnpj(), nome);
        tarifacao.publicar(tarifacao.criarRascunho(id, rota, LocalDate.now(Tarifacao.FUSO).minusDays(1),
                new Tarifacao.Condicoes(1_000, 30, 15, 450, 0, prazo),
                new FaixasPeso(List.of(new FaixaPeso(0, null, centavosPorKg)))));
        return id;
    }

    /** Nota emitida pelo próprio cliente. */
    public NotaFiscal nota(long clienteId) {
        return new NotaFiscal(cadastros.cliente(clienteId).orElseThrow().cnpj(), 1, SEQUENCIA.incrementAndGet());
    }

    public Embarque embarque(long clienteId, Rota rota, NotaFiscal nota) {
        entrarComo(clienteId);
        try {
            var cotacao = contratacao.cotar(null, rota, new Carga(100, 0, 100_000), Contratacao.PESOS_PADRAO);
            return contratacao.contratar(cotacao, cotacao.opcoes().getFirst().transportadoraId(), null, List.of(nota));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    public static void entrarComo(long clienteId) {
        var usuario = new Usuario(2, "cliente@ariel.test", "x", Papel.CLIENTE, clienteId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
    }
}
