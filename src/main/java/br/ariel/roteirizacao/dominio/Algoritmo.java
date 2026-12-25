package br.ariel.roteirizacao.dominio;

/** Os seis algoritmos do comparador (RF09). Só Dijkstra e A* garantem o menor custo. */
public enum Algoritmo {
    LARGURA, PROFUNDIDADE, DIJKSTRA, A_ESTRELA, GULOSA, A_ESTRELA_PONDERADO
}
