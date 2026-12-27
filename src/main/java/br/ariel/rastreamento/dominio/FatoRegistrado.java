package br.ariel.rastreamento.dominio;

import java.time.LocalDateTime;

/** {@code fato} é o nome do código, ou DESCONHECIDO. */
public record FatoRegistrado(long id, int codigo, String fato, LocalDateTime em, String descricao, String canal,
                             boolean foraDeOrdem) {
}
