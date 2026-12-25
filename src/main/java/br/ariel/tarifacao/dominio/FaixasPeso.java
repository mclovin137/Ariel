package br.ariel.tarifacao.dominio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Conjunto ordenado de faixas que cobre de 0 ao infinito, sem buraco nem sobreposição. */
public record FaixasPeso(List<FaixaPeso> itens) {

    public FaixasPeso {
        itens = itens.stream().sorted(Comparator.comparingLong(FaixaPeso::deKg)).toList();
        var problemas = problemas(itens);
        if (!problemas.isEmpty()) {
            throw new FaixasInvalidasException(problemas);
        }
    }

    /**
     * Valor do frete peso com peso de corte: quando a carga paga menos como se pesasse o início de uma
     * faixa seguinte, cobra-se esse valor. Sem isso, 99 kg podem custar mais que 100 kg.
     */
    public long valorCentavos(long pesoKg) {
        long menor = Long.MAX_VALUE;
        for (var faixa : itens) {
            if (faixa.contem(pesoKg)) {
                menor = Math.multiplyExact(pesoKg, faixa.valorKgCentavos());
            } else if (faixa.deKg() > pesoKg) {
                menor = Math.min(menor, Math.multiplyExact(faixa.deKg(), faixa.valorKgCentavos()));
            }
        }
        return menor;
    }

    private static List<String> problemas(List<FaixaPeso> ordenadas) {
        if (ordenadas.isEmpty()) {
            return List.of("a tabela não tem faixas de peso");
        }
        var problemas = new ArrayList<String>();
        Long fimAnterior = 0L;
        for (var faixa : ordenadas) {
            if (fimAnterior == null || faixa.deKg() < fimAnterior) {
                problemas.add("a faixa que começa em " + faixa.deKg() + " kg se sobrepõe à anterior");
            } else if (faixa.deKg() > fimAnterior) {
                problemas.add("falta uma faixa de " + fimAnterior + " a " + faixa.deKg() + " kg");
            }
            boolean avanca = fimAnterior != null && (faixa.ateKg() == null || faixa.ateKg() > fimAnterior);
            fimAnterior = avanca ? faixa.ateKg() : fimAnterior;
        }
        if (fimAnterior != null) {
            problemas.add("falta uma faixa acima de " + fimAnterior + " kg");
        }
        return problemas;
    }
}
