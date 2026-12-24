package br.ariel.tarifacao;

import java.util.List;

/** As faixas não cobrem de 0 ao infinito exatamente uma vez. */
public class FaixasInvalidasException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public FaixasInvalidasException(List<String> problemas) {
        super(String.join("; ", problemas));
    }
}
