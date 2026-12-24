package br.ariel.roteirizacao;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rotas")
class RotasController {

    record Trecho(List<Cidade> cidades, long metros, long segundos, long pedagioCentavos, int expandidas) {
    }

    record Resultado(Algoritmo algoritmo, List<String> cidades, long custo, int expandidas, long microssegundos,
                     boolean otimo) {
    }

    private static final int REPETICOES = 200;

    private final Malha malha;
    private final Roteirizador roteirizador;
    private final ObjectProvider<MapaReal> mapa;

    RotasController(Malha malha, Roteirizador roteirizador, ObjectProvider<MapaReal> mapa) {
        this.malha = malha;
        this.roteirizador = roteirizador;
        this.mapa = mapa;
    }

    @GetMapping("/cidades")
    Collection<Cidade> cidades() {
        return malha.cidades();
    }

    @GetMapping
    ResponseEntity<Trecho> rota(@RequestParam String de, @RequestParam String para, @RequestParam Criterio criterio) {
        return ResponseEntity.of(roteirizador.melhorRota(de, para, criterio).map(r -> new Trecho(
                r.cidades().stream().map(malha::cidade).toList(), malha.somar(r.cidades(), Criterio.DISTANCIA, criterio),
                malha.somar(r.cidades(), Criterio.TEMPO, criterio), malha.somar(r.cidades(), Criterio.PEDAGIO, criterio),
                r.expandidas())));
    }

    /** O tempo é a média de várias execuções, só para comparar os algoritmos entre si. */
    @GetMapping("/comparacao")
    List<Resultado> comparar(@RequestParam String de, @RequestParam String para, @RequestParam Criterio criterio) {
        long otimo = roteirizador.buscar(de, para, criterio, Algoritmo.DIJKSTRA).map(Rota::custo).orElse(-1L);
        return Arrays.stream(Algoritmo.values()).flatMap(a -> {
            long inicio = System.nanoTime();
            for (int i = 1; i < REPETICOES; i++) {
                roteirizador.buscar(de, para, criterio, a);
            }
            var rota = roteirizador.buscar(de, para, criterio, a);
            long media = (System.nanoTime() - inicio) / REPETICOES / 1_000;
            return rota.stream().map(r -> new Resultado(a, r.cidades(), r.custo(), r.expandidas(), media,
                    r.custo() == otimo));
        }).toList();
    }

    /** 404 quando o mapa real não está instalado ou não cobre o trajeto. */
    @GetMapping("/mapa")
    ResponseEntity<MapaReal.Trajeto> mapa(@RequestParam String de, @RequestParam String para) {
        var instalado = mapa.getIfAvailable();
        return instalado == null ? ResponseEntity.notFound().build()
                : ResponseEntity.of(instalado.entre(malha.cidade(de), malha.cidade(para)));
    }
}
