package br.ariel.roteirizacao.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RoteirizadorTest {

    @Test
    void aEstrelaTemOMesmoCustoDoDijkstraEm1000ParesPorCriterio() {
        var sorteio = new Random(7);
        var malha = sortearMalha(sorteio, 400);
        var rotas = new Roteirizador(malha);
        long expandidasDijkstra = 0;
        long expandidasAEstrela = 0;
        for (var criterio : Criterio.values()) {
            for (int par = 0; par < 1_000; par++) {
                String de = "C" + sorteio.nextInt(400);
                String para = "C" + sorteio.nextInt(400);
                var dijkstra = rotas.buscar(de, para, criterio, Algoritmo.DIJKSTRA);
                var aEstrela = rotas.melhorRota(de, para, criterio);
                assertEquals(dijkstra.map(Rota::custo), aEstrela.map(Rota::custo));
                if (criterio == Criterio.DISTANCIA) {
                    expandidasDijkstra += dijkstra.map(Rota::expandidas).orElse(0);
                    expandidasAEstrela += aEstrela.map(Rota::expandidas).orElse(0);
                }
            }
        }
        assertTrue(expandidasAEstrela < expandidasDijkstra, "o A* deveria expandir menos cidades");
    }

    @Test
    void osSeisAlgoritmosChegamENenhumVenceODijkstra() {
        var rotas = new Roteirizador(goiasSaoPaulo());
        long otimo = rotas.buscar("GYN", "SAO", Criterio.DISTANCIA, Algoritmo.DIJKSTRA).orElseThrow().custo();
        for (var algoritmo : Algoritmo.values()) {
            var rota = rotas.buscar("GYN", "SAO", Criterio.DISTANCIA, algoritmo).orElseThrow();
            assertEquals("GYN", rota.cidades().getFirst());
            assertEquals("SAO", rota.cidades().getLast());
            assertTrue(rota.custo() >= otimo, algoritmo + " não pode custar menos que o ótimo");
        }
    }

    @Test
    void criterioMudaOCaminho() {
        var rotas = new Roteirizador(goiasSaoPaulo());
        assertEquals(List.of("GYN", "ITB", "UDI", "SAO"),
                rotas.melhorRota("GYN", "SAO", Criterio.DISTANCIA).orElseThrow().cidades());
        assertEquals(List.of("GYN", "CTL", "UDI", "SAO"),
                rotas.melhorRota("GYN", "SAO", Criterio.PEDAGIO).orElseThrow().cidades());
    }

    @Test
    void semCaminhoDevolveVazioEDestinoIgualCustaZero() {
        var isolada = new Cidade("XXX", "Isolada", 0, 0);
        var rotas = new Roteirizador(new Malha(List.of(GOIANIA, isolada), List.of()));
        for (var algoritmo : Algoritmo.values()) {
            assertEquals(Optional.empty(), rotas.buscar("GYN", "XXX", Criterio.TEMPO, algoritmo));
            assertEquals(0L, rotas.buscar("GYN", "GYN", Criterio.TEMPO, algoritmo).orElseThrow().custo());
        }
    }

    @Test
    void recusaMalhaInconsistente() {
        assertThrows(IllegalArgumentException.class, () -> new Malha(List.of(GOIANIA, GOIANIA), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new Malha(List.of(GOIANIA, UBERLANDIA), List.of(new Estrada("GYN", "UDI", 1_000, 60, 0))));
        assertThrows(IllegalArgumentException.class, () -> new Estrada("GYN", "UDI", 0, 60, 0));
        var rotas = new Roteirizador(goiasSaoPaulo());
        assertThrows(IllegalArgumentException.class, () -> rotas.melhorRota("GYN", "ZZZ", Criterio.TEMPO));
    }

    private static final Cidade GOIANIA = new Cidade("GYN", "Goiânia", -16.68, -49.25);
    private static final Cidade UBERLANDIA = new Cidade("UDI", "Uberlândia", -18.92, -48.28);

    private static Malha goiasSaoPaulo() {
        return new Malha(List.of(GOIANIA, UBERLANDIA, new Cidade("ITB", "Itumbiara", -18.42, -49.21),
                new Cidade("CTL", "Catalão", -18.17, -47.95), new Cidade("SAO", "São Paulo", -23.55, -46.63)),
                List.of(new Estrada("GYN", "ITB", 205_000, 9_225, 800), new Estrada("ITB", "UDI", 135_000, 6_075, 800),
                        new Estrada("GYN", "CTL", 260_000, 13_765, 0), new Estrada("CTL", "UDI", 110_000, 5_657, 0),
                        new Estrada("UDI", "SAO", 590_000, 24_000, 12_000)));
    }

    /** Cidades aleatórias; cada estrada mede de 1 a 1,6 vez a linha reta. */
    private static Malha sortearMalha(Random sorteio, int tamanho) {
        var cidades = new ArrayList<Cidade>();
        for (int i = 0; i < tamanho; i++) {
            cidades.add(new Cidade("C" + i, "C" + i, -25 + 12 * sorteio.nextDouble(), -56 + 12 * sorteio.nextDouble()));
        }
        var estradas = new ArrayList<Estrada>();
        for (int i = 0; i < tamanho * 4; i++) {
            var a = cidades.get(sorteio.nextInt(tamanho));
            var b = cidades.get(sorteio.nextInt(tamanho));
            if (a == b) {
                continue;
            }
            long metros = (long) Math.ceil(a.metrosAte(b) * (1 + 0.6 * sorteio.nextDouble())) + 1;
            estradas.add(new Estrada(a.sigla(), b.sigla(), metros, metros / (12 + sorteio.nextInt(18)) + 1,
                    sorteio.nextInt(8_000)));
        }
        return new Malha(cidades, estradas);
    }
}
