package br.ariel.contratacao.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record EmbarqueDTO(long id, UUID cotacaoId, long clienteId, long transportadoraId, long totalCentavos, LocalDate previsao,
                          String justificativa, String chaveCte, String protocoloCte, Instant criadoEm) {
}
