package br.ariel.acesso;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** Freia tentativa de adivinhar senha, em memória: por minuto, dez logins por endereço e trinta por conta. */
class LimiteDeLogin extends OncePerRequestFilter {

    private static final int POR_ENDERECO = 10;
    private static final int POR_CONTA = 30;
    private static final int MAX_CHAVES = 10_000;
    private static final Duration JANELA = Duration.ofMinutes(1);

    private record Contagem(Instant inicio, int total) {
    }

    private final Map<String, Contagem> contagens = new ConcurrentHashMap<>();
    /** O mesmo casamento de caminho do Spring Security: "/api/%6cogin" também é login. */
    private final RequestMatcher login = PathPatternRequestMatcher.pathPattern(HttpMethod.POST, SegurancaConfig.LOGIN);
    private final Clock relogio;

    LimiteDeLogin(Clock relogio) {
        this.relogio = relogio;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest requisicao) {
        return !login.matches(requisicao);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        String conta = String.valueOf(requisicao.getParameter("username")).strip().toLowerCase(Locale.ROOT);
        if (permitir("ip:" + requisicao.getRemoteAddr(), POR_ENDERECO) && permitir("conta:" + conta, POR_CONTA)) {
            cadeia.doFilter(requisicao, resposta);
        } else {
            resposta.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        }
    }

    boolean permitir(String chave, int maximo) {
        var agora = relogio.instant();
        var limite = agora.minus(JANELA);
        if (contagens.size() >= MAX_CHAVES) {
            contagens.values().removeIf(c -> c.inicio().isBefore(limite));
        }
        var atual = contagens.merge(chave, new Contagem(agora, 1), (antiga, nova) ->
                antiga.inicio().isBefore(limite) ? nova : new Contagem(antiga.inicio(), antiga.total() + 1));
        return atual.total() <= maximo;
    }
}
