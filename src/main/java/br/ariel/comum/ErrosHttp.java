package br.ariel.comum;

import jakarta.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Regra de negócio recusada vira 400 ou 409 com a mensagem do domínio, que nunca traz dado interno. */
@RestControllerAdvice
class ErrosHttp {

    private static final Logger LOG = LoggerFactory.getLogger(ErrosHttp.class);

    @ExceptionHandler
    ProblemDetail entradaInvalida(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail conflito(IllegalStateException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail valorGrandeDemais(ArithmeticException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "valor grande demais para calcular");
    }

    @ExceptionHandler
    ProblemDetail repetido(DuplicateKeyException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "já existe um cadastro com esses dados");
    }

    /**
     * Última barreira para o que as pessoas digitam. A mensagem do banco traz a linha recusada: ficam só o código do erro
     * e a rota. No webhook a recusa é defeito nosso, e o 500 faz a transportadora tentar de novo.
     */
    @ExceptionHandler
    ProblemDetail recusadoPeloBanco(DataIntegrityViolationException e, HttpServletRequest pedido) {
        String codigo = e.getMostSpecificCause() instanceof SQLException s ? s.getSQLState() : "desconhecido";
        LOG.warn("o banco recusou um dado: erro {} em {} {}", codigo, pedido.getMethod(), pedido.getRequestURI());
        if (pedido.getRequestURI().startsWith("/api/v1/webhooks/")) {
            return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "há um dado inválido ou uma referência que não existe");
    }
}
