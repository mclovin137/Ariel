package br.ariel.roteirizacao.dominio;

import java.util.List;

/** Caminho encontrado; {@code expandidas} conta as cidades visitadas pela busca. */
public record Rota(List<String> cidades, long custo, int expandidas) {

    public Rota {
        cidades = List.copyOf(cidades);
    }
}
