package br.ariel.comum.dto;

import java.util.List;

/** Mande {@code proximo} em {@code cursor} para receber a página seguinte; ele vem nulo na última. */
public record PaginaDTO<T>(List<T> itens, String proximo) {
}
