package br.ariel.roteirizacao.dominio;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Grafo imutável de cidades: pode ser lido por várias threads sem trava. */
public final class Malha {

    record Aresta(int destino, Estrada estrada) {
    }

    private final List<Cidade> cidades;
    private final Map<String, Integer> indices = new HashMap<>();
    private final List<List<Aresta>> vizinhos = new ArrayList<>();
    private final double velocidadeMaxima;

    public Malha(Collection<Cidade> cidades, Collection<Estrada> estradas) {
        this.cidades = List.copyOf(cidades);
        for (var cidade : this.cidades) {
            if (indices.put(cidade.sigla(), indices.size()) != null) {
                throw new IllegalArgumentException("cidade repetida: " + cidade.sigla());
            }
            vizinhos.add(new ArrayList<>());
        }
        double maxima = 0;
        for (var e : estradas) {
            int a = indice(e.de());
            int b = indice(e.para());
            double linhaReta = this.cidades.get(a).metrosAte(this.cidades.get(b));
            if (e.metros() < linhaReta) {
                throw new IllegalArgumentException("estrada " + e.de() + "-" + e.para()
                        + " mais curta que a linha reta: o A* deixaria de ser ótimo");
            }
            vizinhos.get(a).add(new Aresta(b, e));
            vizinhos.get(b).add(new Aresta(a, e));
            maxima = Math.max(maxima, (double) e.metros() / e.segundos());
        }
        this.velocidadeMaxima = maxima;
    }

    public List<Cidade> cidades() {
        return cidades;
    }

    public Cidade cidade(String sigla) {
        return cidades.get(indice(sigla));
    }

    /** Soma uma medida ao longo do caminho, usando em cada trecho a estrada que o critério da busca escolheria. */
    public long somar(List<String> caminho, Criterio medida, Criterio criterioDaBusca) {
        long total = 0;
        for (int i = 1; i < caminho.size(); i++) {
            int destino = indice(caminho.get(i));
            total += vizinhos(indice(caminho.get(i - 1))).stream().filter(a -> a.destino() == destino)
                    .map(Aresta::estrada).min(Comparator.comparingLong(criterioDaBusca::custo)).map(medida::custo)
                    .orElseThrow();
        }
        return total;
    }

    int tamanho() {
        return cidades.size();
    }

    int indice(String sigla) {
        Integer indice = indices.get(sigla);
        if (indice == null) {
            throw new IllegalArgumentException("cidade desconhecida: " + sigla);
        }
        return indice;
    }

    String sigla(int indice) {
        return cidades.get(indice).sigla();
    }

    List<Aresta> vizinhos(int indice) {
        return vizinhos.get(indice);
    }

    /** Estimativa do custo restante, na unidade do critério. Nunca passa do custo real. */
    long estimativa(int de, int para, Criterio criterio) {
        double metros = cidades.get(de).metrosAte(cidades.get(para));
        return switch (criterio) {
            case DISTANCIA -> (long) metros;
            case TEMPO -> velocidadeMaxima == 0 ? 0 : (long) (metros / velocidadeMaxima);
            case PEDAGIO -> 0;
        };
    }
}
