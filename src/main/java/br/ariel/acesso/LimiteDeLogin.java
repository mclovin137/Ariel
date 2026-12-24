package br.ariel.acesso;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/** Freia tentativa de adivinhar senha: no máximo dez logins por minuto por endereço, em memória. */
class LimiteDeLogin extends OncePerRequestFilter {

    private static final int MAXIMO = 10;
    private static final int MAX_ENDERECOS = 10_000;
    private static final Duration JANELA = Duration.ofMinutes(1);

    private record Contagem(Instant inicio, int total) {
    }

    private final Map<String, Contagem> porEndereco = new ConcurrentHashMap<>();
    private final Clock relogio;

    LimiteDeLogin(Clock relogio) {
        this.relogio = relogio;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest requisicao) {
        return !("POST".equals(requisicao.getMethod()) && SegurancaConfig.LOGIN.equals(requisicao.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        if (permitir(requisicao.getRemoteAddr())) {
            cadeia.doFilter(requisicao, resposta);
        } else {
            resposta.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        }
    }

    boolean permitir(String endereco) {
        var agora = relogio.instant();
        var limite = agora.minus(JANELA);
        if (porEndereco.size() >= MAX_ENDERECOS) {
            porEndereco.values().removeIf(c -> c.inicio().isBefore(limite));
        }
        var atual = porEndereco.merge(endereco, new Contagem(agora, 1), (antiga, nova) ->
                antiga.inicio().isBefore(limite) ? nova : new Contagem(antiga.inicio(), antiga.total() + 1));
        return atual.total() <= MAXIMO;
    }
}
