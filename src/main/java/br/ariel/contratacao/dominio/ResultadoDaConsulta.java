package br.ariel.contratacao.dominio;

import java.util.List;

/** {@code semResposta} traz o nome das fontes que falharam ou passaram do prazo. */
public record ResultadoDaConsulta(List<Proposta> propostas, List<String> semResposta) {
}
