package br.ariel.roteirizacao.dominio;

public enum Criterio {
    DISTANCIA, TEMPO, PEDAGIO;

    long custo(Estrada e) {
        return switch (this) {
            case DISTANCIA -> e.metros();
            case TEMPO -> e.segundos();
            case PEDAGIO -> e.pedagioCentavos();
        };
    }
}
