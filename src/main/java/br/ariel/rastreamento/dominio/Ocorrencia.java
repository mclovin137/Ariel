package br.ariel.rastreamento.dominio;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Fato informado pela transportadora. O minuto é a menor precisão comum entre webhook (segundos) e OCOREN
 * (minutos); truncar aqui faz o mesmo fato ter a mesma chave nos dois canais.
 */
public record Ocorrencia(int codigo, LocalDateTime em, String descricao) {

    public Ocorrencia {
        em = em.truncatedTo(ChronoUnit.MINUTES);
    }
}
