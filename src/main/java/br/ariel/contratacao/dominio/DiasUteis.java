package br.ariel.contratacao.dominio;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** Soma dias úteis de segunda a sexta. Feriados não entram na conta. */
public final class DiasUteis {

    private DiasUteis() {
    }

    public static LocalDate somar(LocalDate inicio, int dias) {
        var data = inicio;
        for (int restantes = dias; restantes > 0; ) {
            data = data.plusDays(1);
            if (data.getDayOfWeek() != DayOfWeek.SATURDAY && data.getDayOfWeek() != DayOfWeek.SUNDAY) {
                restantes--;
            }
        }
        return data;
    }
}
