package br.ariel.comum.builder;

import br.ariel.comum.dominio.Pagina;
import br.ariel.comum.dto.PaginaDTO;
import java.util.function.Function;

public final class PaginaBuilder {

    private PaginaBuilder() {
    }

    public static <D, R> PaginaDTO<R> resposta(Pagina<D> pagina, Function<D, R> item) {
        return new PaginaDTO<>(pagina.itens().stream().map(item).toList(), pagina.proximo());
    }
}
