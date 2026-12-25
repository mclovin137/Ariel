package br.ariel.rastreamento.dominio;

import java.time.LocalDateTime;
import java.util.UUID;

/** Novidade para o cliente. Fato antigo ou repetido não publica evento. */
public record EmbarqueMudouDeEstado(UUID id, long embarqueId, long clienteId, String chaveCte, CodigoOcorrencia fato,
                                    LocalDateTime em) {
}
