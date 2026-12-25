package br.ariel.rastreamento.dto;

import java.util.List;

public record ImportacaoDTO(int aceitas, int repetidas, int emRevisao, List<String> erros) {
}
