package br.ariel.comum.dominio;

import java.util.List;
import java.util.function.Function;

/** Parte de uma listagem. {@code proximo} é o cursor da página seguinte; nulo na última. */
public record Pagina<T>(List<T> itens, String proximo) {

    /** {@code lidos} vem do banco com {@link Limite#comSobra()} itens; o que sobra só prova que há mais. */
    public static <T> Pagina<T> de(List<T> lidos, Limite limite, Function<T, ?> cursor) {
        if (lidos.size() <= limite.itens()) {
            return new Pagina<>(List.copyOf(lidos), null);
        }
        var itens = List.copyOf(lidos.subList(0, limite.itens()));
        return new Pagina<>(itens, cursor.apply(itens.getLast()).toString());
    }
}
