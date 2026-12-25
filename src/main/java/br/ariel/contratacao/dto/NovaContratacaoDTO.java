package br.ariel.contratacao.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record NovaContratacaoDTO(@NotNull UUID cotacaoId, @NotNull Long transportadoraId, @Size(max = 500) String justificativa,
                                 @NotNull @Size(max = 50) List<@NotNull NotaDTO> notas) {

    /** Quem emitiu, a série e o número: é o que o OCOREN informa. */
    public record NotaDTO(String cnpjEmissor, int serie, long numero) {
    }
}
