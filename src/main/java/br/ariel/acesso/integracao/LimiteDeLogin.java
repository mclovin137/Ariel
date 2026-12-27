package br.ariel.acesso.integracao;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Freia tentativa de adivinhar senha, em memória: por minuto, dez logins por endereço e trinta por conta. O limite
 * por conta deixa um atacante com vários endereços atrasar o login de alguém; foi aceito em troca de barrar o ataque.
 */
public class LimiteDeLogin extends OncePerRequestFilter {

    private static final int POR_ENDERECO = 10;
    private static final int POR_CONTA = 30;
    private static final int MAX_EMAIL = 254;
    private static final Duration JANELA = Duration.ofMinutes(1);

    private record Contagem(Instant inicio, int total) {
    }

    private final Map<String, Contagem> contagens = new ConcurrentHashMap<>();
    /** O mesmo casamento de caminho do Spring Security: "/api/v1/%6cogin" também é login. */
    private final RequestMatcher login = PathPatternRequestMatcher.pathPattern(HttpMethod.POST, SegurancaConfig.LOGIN);
    private final Clock relogio;
    private volatile Instant proximaLimpeza = Instant.EPOCH;

    public LimiteDeLogin(Clock relogio) {
        this.relogio = relogio;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest requisicao) {
        return !login.matches(requisicao);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        String informado = String.valueOf(requisicao.getParameter("username"));
        if (informado.length() > MAX_EMAIL) {   // antes de contar: o nome vira chave em memória
            resposta.setStatus(HttpStatus.UNAUTHORIZED.value());
            return;
        }
        String conta = informado.strip().toLowerCase(Locale.ROOT);
        if (permitir("ip:" + requisicao.getRemoteAddr(), POR_ENDERECO) && permitir("conta:" + conta, POR_CONTA)) {
            cadeia.doFilter(requisicao, resposta);
        } else {
            resposta.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        }
    }

    public int chavesGuardadas() {
        return contagens.size();
    }

    public boolean permitir(String chave, int maximo) {
        var agora = relogio.instant();
        var limite = agora.minus(JANELA);
        if (proximaLimpeza.isBefore(agora)) {
            proximaLimpeza = agora.plus(JANELA);
            contagens.values().removeIf(c -> c.inicio().isBefore(limite));
        }
        var atual = contagens.merge(chave, new Contagem(agora, 1), (antiga, nova) ->
                antiga.inicio().isBefore(limite) ? nova : new Contagem(antiga.inicio(), antiga.total() + 1));
        return atual.total() <= maximo;
    }
}
