package br.ariel.tarifacao.dominio;

import java.time.ZoneId;

/** O dia de uma tabela é o dia em São Paulo, onde quer que o servidor esteja. */
public final class Calendario {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private Calendario() {
    }
}
