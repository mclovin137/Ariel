package br.ariel.acesso.integracao;

import jakarta.servlet.DispatcherType;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

@Configuration
@EnableMethodSecurity
class SegurancaConfig {

    static final String LOGIN = "/api/v1/login";
    private static final String WEBHOOKS = "/api/v1/webhooks/**";

    /** Saúde e métricas ficam na porta de gestão, que não sai da máquina; o Caddy só repassa /api. */
    @Bean
    @Order(1)
    SecurityFilterChain gestao(HttpSecurity http) throws Exception {
        return http.securityMatcher(EndpointRequest.toAnyEndpoint())
                .authorizeHttpRequests(r -> r.anyRequest().permitAll()).build();
    }

    /** Só existe com a documentação ligada, que é coisa de desenvolvimento. */
    @Bean
    @Order(2)
    @ConditionalOnBooleanProperty("springdoc.api-docs.enabled")
    SecurityFilterChain documentacao(HttpSecurity http) throws Exception {
        return http.securityMatcher("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
                .authorizeHttpRequests(r -> r.anyRequest().permitAll()).build();
    }

    @Bean
    SecurityFilterChain seguranca(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(r -> r
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()   // o erro mantém o próprio status
                        .requestMatchers(WEBHOOKS, "/api/v1/csrf").permitAll()   // o webhook confere a própria assinatura
                        .anyRequest().authenticated())
                .csrf(c -> c.spa().ignoringRequestMatchers(WEBHOOKS))
                .formLogin(f -> f.loginProcessingUrl(LOGIN)
                        .successHandler((req, res, a) -> res.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((req, res, e) -> res.setStatus(HttpStatus.UNAUTHORIZED.value())))
                .logout(l -> l.logoutUrl("/api/v1/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new LimiteDeLogin(Clock.systemUTC()), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder codificadorDeSenha() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
