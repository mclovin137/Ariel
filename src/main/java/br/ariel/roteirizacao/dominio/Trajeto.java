package br.ariel.roteirizacao.dominio;

import java.util.List;

/** Caminho em estrada real; cada ponto é latitude e longitude. */
public record Trajeto(long metros, long segundos, List<double[]> pontos) {
}
