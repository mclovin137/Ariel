package br.ariel.rastreamento.dto;

import br.ariel.rastreamento.dominio.EstadoEmbarque;
import java.time.LocalDateTime;
import java.util.List;

/** Os fatos mais recentes, em ordem de acontecimento. {@code proximo} é o cursor dos anteriores; nulo quando não há. */
public record LinhaDoTempoDTO(SituacaoDTO situacao, List<OcorrenciaDTO> ocorrencias, String proximo) {

    public record SituacaoDTO(EstadoEmbarque estado, boolean atraso, boolean avaria, boolean emRevisao) {
    }

    public record OcorrenciaDTO(int codigo, String fato, LocalDateTime em, String descricao, String canal,
                                boolean foraDeOrdem) {
    }
}
