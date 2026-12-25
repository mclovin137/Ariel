package br.ariel.roteirizacao.actor;

import br.ariel.roteirizacao.dominio.Algoritmo;
import br.ariel.roteirizacao.dominio.Criterio;
import br.ariel.roteirizacao.dominio.Rota;
import br.ariel.roteirizacao.dominio.Roteirizador;
import br.ariel.roteirizacao.dto.ComparacaoDTO;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** O tempo é a média de várias execuções, só para comparar os algoritmos entre si. */
@Component
public class CompararAlgoritmosActor {

    private static final int REPETICOES = 200;

    private final Roteirizador roteirizador;

    CompararAlgoritmosActor(Roteirizador roteirizador) {
        this.roteirizador = roteirizador;
    }

    public List<ComparacaoDTO> executar(String de, String para, Criterio criterio) {
        long otimo = roteirizador.buscar(de, para, criterio, Algoritmo.DIJKSTRA).map(Rota::custo).orElse(-1L);
        return Arrays.stream(Algoritmo.values()).flatMap(a -> medir(de, para, criterio, a, otimo).stream()).toList();
    }

    private Optional<ComparacaoDTO> medir(String de, String para, Criterio criterio, Algoritmo algoritmo, long otimo) {
        long inicio = System.nanoTime();
        for (int i = 1; i < REPETICOES; i++) {
            roteirizador.buscar(de, para, criterio, algoritmo);
        }
        var rota = roteirizador.buscar(de, para, criterio, algoritmo);
        long media = (System.nanoTime() - inicio) / REPETICOES / 1_000;
        return rota.map(r -> new ComparacaoDTO(algoritmo, r.cidades(), r.custo(), r.expandidas(), media, r.custo() == otimo));
    }
}
