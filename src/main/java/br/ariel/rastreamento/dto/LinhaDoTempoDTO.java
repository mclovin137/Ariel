package br.ariel.rastreamento.dto;

import br.ariel.rastreamento.dominio.EstadoEmbarque;
import java.time.LocalDateTime;
import java.util.List;

public record LinhaDoTempoDTO(SituacaoDTO situacao, List<OcorrenciaDTO> ocorrencias) {

    public record SituacaoDTO(EstadoEmbarque estado, boolean atraso, boolean avaria, boolean emRevisao) {
    }

    public record OcorrenciaDTO(int codigo, String fato, LocalDateTime em, String descricao, String canal,
                                boolean foraDeOrdem) {
    }
}
