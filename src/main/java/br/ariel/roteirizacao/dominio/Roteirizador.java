package br.ariel.roteirizacao.dominio;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.Optional;
import java.util.PriorityQueue;

/** Busca de rotas próprias do projeto, com os seis algoritmos do comparador. */
public final class Roteirizador {

    private static final long PESO_PONDERADO = 2;

    private record No(int cidade, long custo, long prioridade) {
    }

    private final Malha malha;

    public Roteirizador(Malha malha) {
        this.malha = malha;
    }

    public Optional<Rota> melhorRota(String origem, String destino, Criterio criterio) {
        return buscar(origem, destino, criterio, Algoritmo.A_ESTRELA);
    }

    public Optional<Rota> buscar(String origem, String destino, Criterio criterio, Algoritmo algoritmo) {
        int de = malha.indice(origem);
        int para = malha.indice(destino);
        return switch (algoritmo) {
            case LARGURA, PROFUNDIDADE -> semPeso(de, para, criterio, algoritmo == Algoritmo.PROFUNDIDADE);
            case DIJKSTRA, A_ESTRELA, GULOSA, A_ESTRELA_PONDERADO -> comPrioridade(de, para, criterio, algoritmo);
        };
    }

    /** Largura usa a fronteira como fila; profundidade, como pilha. */
    private Optional<Rota> semPeso(int de, int para, Criterio criterio, boolean pilha) {
        var anterior = anteriores();
        var custo = new long[malha.tamanho()];
        var visto = new boolean[malha.tamanho()];
        var fronteira = new ArrayDeque<Integer>();
        fronteira.add(de);
        visto[de] = true;
        int expandidas = 0;
        while (!fronteira.isEmpty()) {
            int atual = pilha ? fronteira.removeLast() : fronteira.removeFirst();
            expandidas++;
            if (atual == para) {
                return Optional.of(rota(anterior, para, custo[para], expandidas));
            }
            for (var aresta : malha.vizinhos(atual)) {
                if (!visto[aresta.destino()]) {
                    visto[aresta.destino()] = true;
                    anterior[aresta.destino()] = atual;
                    custo[aresta.destino()] = custo[atual] + criterio.custo(aresta.estrada());
                    fronteira.addLast(aresta.destino());
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Um nó volta à fronteira sempre que aparece um caminho mais barato até ele. Isso mantém Dijkstra e A*
     * ótimos mesmo com a estimativa truncada para inteiro.
     */
    private Optional<Rota> comPrioridade(int de, int para, Criterio criterio, Algoritmo algoritmo) {
        var anterior = anteriores();
        var melhor = new long[malha.tamanho()];
        Arrays.fill(melhor, Long.MAX_VALUE);
        melhor[de] = 0;
        var fronteira = new PriorityQueue<No>(Comparator.comparingLong(No::prioridade).thenComparingInt(No::cidade));
        fronteira.add(new No(de, 0, 0));
        int expandidas = 0;
        while (!fronteira.isEmpty()) {
            var atual = fronteira.remove();
            if (atual.custo() > melhor[atual.cidade()]) {
                continue;
            }
            expandidas++;
            if (atual.cidade() == para) {
                return Optional.of(rota(anterior, para, atual.custo(), expandidas));
            }
            for (var aresta : malha.vizinhos(atual.cidade())) {
                long novo = atual.custo() + criterio.custo(aresta.estrada());
                if (novo < melhor[aresta.destino()]) {
                    melhor[aresta.destino()] = novo;
                    anterior[aresta.destino()] = atual.cidade();
                    long estimativa = malha.estimativa(aresta.destino(), para, criterio);
                    fronteira.add(new No(aresta.destino(), novo, prioridade(algoritmo, novo, estimativa)));
                }
            }
        }
        return Optional.empty();
    }

    private static long prioridade(Algoritmo algoritmo, long custo, long estimativa) {
        return switch (algoritmo) {
            case A_ESTRELA -> custo + estimativa;
            case A_ESTRELA_PONDERADO -> custo + PESO_PONDERADO * estimativa;
            case GULOSA -> estimativa;
            default -> custo;
        };
    }

    private int[] anteriores() {
        var anterior = new int[malha.tamanho()];
        Arrays.fill(anterior, -1);
        return anterior;
    }

    private Rota rota(int[] anterior, int destino, long custo, int expandidas) {
        var caminho = new LinkedList<String>();
        for (int c = destino; c >= 0; c = anterior[c]) {
            caminho.addFirst(malha.sigla(c));
        }
        return new Rota(caminho, custo, expandidas);
    }
}
