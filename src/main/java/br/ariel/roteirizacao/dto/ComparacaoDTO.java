package br.ariel.roteirizacao.dto;

import br.ariel.roteirizacao.dominio.Algoritmo;
import java.util.List;

public record ComparacaoDTO(Algoritmo algoritmo, List<String> cidades, long custo, int expandidas, long microssegundos,
                            boolean otimo) {
}
