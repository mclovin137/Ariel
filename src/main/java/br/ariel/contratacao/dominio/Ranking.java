package br.ariel.contratacao.dominio;

import java.util.Comparator;
import java.util.List;

/** Ordena ofertas por custo, prazo e desempenho. Só inteiros, para o resultado ser reproduzível. */
public final class Ranking {

    public record Pesos(int custo, int prazo, int desempenho) {

        public Pesos {
            if (custo < 0 || prazo < 0 || desempenho < 0 || custo + prazo == 0) {
                throw new IllegalArgumentException("pesos não podem ser negativos; custo ou prazo precisa contar");
            }
        }
    }

    /** Nota de 0 a 10.000. */
    public record Colocada(Oferta oferta, int nota) {
    }

    private Ranking() {
    }

    public static List<Colocada> ordenar(List<Oferta> ofertas, Pesos pesos) {
        long menorCusto = ofertas.stream().mapToLong(Oferta::totalCentavos).min().orElse(0);
        long menorPrazo = ofertas.stream().mapToLong(Oferta::prazoDiasUteis).min().orElse(0);
        return ofertas.stream()
                .map(o -> new Colocada(o, nota(o, pesos, menorCusto, menorPrazo)))
                .sorted(Comparator.comparingInt(Colocada::nota).reversed()
                        .thenComparingLong(c -> c.oferta().totalCentavos())
                        .thenComparingLong(c -> c.oferta().transportadoraId()))
                .toList();
    }

    /** Sem histórico, o peso do desempenho sai da conta: transportadora nova não ganha nem perde por isso. */
    private static int nota(Oferta o, Pesos pesos, long menorCusto, long menorPrazo) {
        long soma = pesos.custo() * proporcao(menorCusto, o.totalCentavos())
                + pesos.prazo() * proporcao(menorPrazo, o.prazoDiasUteis());
        long divisor = (long) pesos.custo() + pesos.prazo();
        if (o.desempenhoBp() != null) {
            soma += (long) pesos.desempenho() * o.desempenhoBp();
            divisor += pesos.desempenho();
        }
        return Math.toIntExact(soma / divisor);
    }

    private static long proporcao(long melhor, long valor) {
        return valor == 0 ? Oferta.MAXIMO_BP : Math.multiplyExact(melhor, (long) Oferta.MAXIMO_BP) / valor;
    }
}
