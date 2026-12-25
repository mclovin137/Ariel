package br.ariel.contratacao.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.ariel.contratacao.dominio.Ranking.Pesos;
import java.util.List;
import org.junit.jupiter.api.Test;

class RankingTest {

    private static final Oferta BARATA = new Oferta(1, 10_000, 5, 8_000);
    private static final Oferta RAPIDA = new Oferta(2, 20_000, 1, 8_000);

    @Test
    void pesoDefineQuemVence() {
        assertEquals(BARATA, primeira(List.of(RAPIDA, BARATA), new Pesos(1, 0, 0)));
        assertEquals(RAPIDA, primeira(List.of(RAPIDA, BARATA), new Pesos(0, 1, 0)));
    }

    @Test
    void desempenhoDesempataOfertasIguais() {
        var pontual = new Oferta(3, 10_000, 5, 9_500);
        assertEquals(pontual, primeira(List.of(BARATA, pontual), new Pesos(5, 3, 2)));
    }

    @Test
    void semHistoricoODesempenhoSaiDaConta() {
        var nova = new Oferta(4, 10_000, 5, null);
        assertEquals(10_000, Ranking.ordenar(List.of(nova), new Pesos(5, 3, 2)).getFirst().nota());
    }

    @Test
    void ordemDeChegadaNaoMudaOResultado() {
        var a = new Oferta(7, 10_000, 5, null);
        var b = new Oferta(6, 10_000, 5, null);
        var pesos = new Pesos(1, 1, 0);
        assertEquals(Ranking.ordenar(List.of(a, b), pesos), Ranking.ordenar(List.of(b, a), pesos));
        assertEquals(List.of(), Ranking.ordenar(List.of(), pesos));
    }

    @Test
    void recusaPesosEOfertasInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> new Pesos(0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Oferta(1, 1, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new Oferta(1, 1, 1, 10_001));
    }

    private static Oferta primeira(List<Oferta> ofertas, Pesos pesos) {
        return Ranking.ordenar(ofertas, pesos).getFirst().oferta();
    }
}
