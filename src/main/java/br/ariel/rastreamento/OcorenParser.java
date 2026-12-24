package br.ariel.rastreamento;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

/** Arquivo OCOREN de largura fixa (layout simplificado do caderno). Só o registro 342 traz ocorrência. */
public final class OcorenParser {

    /** O arquivo identifica a nota fiscal, não o CT-e; quem liga nota e embarque é a contratação. */
    public record Registro(String cnpjEmissor, String serieNota, String numeroNota, Ocorrencia ocorrencia) {
    }

    /** Linhas recusadas são devolvidas, nunca descartadas. */
    public record Resultado(List<Registro> registros, List<String> erros) {
    }

    private static final String REGISTRO_OCORRENCIA = "342";
    private static final int FIM_DATA = 42;
    private static final int MAX_LINHAS = 10_000;
    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("ddMMuuuuHHmm").withResolverStyle(ResolverStyle.STRICT);

    private OcorenParser() {
    }

    public static Resultado ler(String arquivo) {
        var linhas = arquivo.lines().limit(MAX_LINHAS + 1L).toList();
        if (linhas.size() > MAX_LINHAS) {
            throw new IllegalArgumentException("OCOREN com mais de " + MAX_LINHAS + " linhas");
        }
        var registros = new ArrayList<Registro>();
        var erros = new ArrayList<String>();
        for (int i = 0; i < linhas.size(); i++) {
            if (!linhas.get(i).startsWith(REGISTRO_OCORRENCIA)) {
                continue;
            }
            try {
                registros.add(registro(linhas.get(i)));
            } catch (DateTimeException | IllegalArgumentException e) {
                erros.add("linha " + (i + 1) + ": " + e.getMessage());
            }
        }
        return new Resultado(List.copyOf(registros), List.copyOf(erros));
    }

    private static Registro registro(String l) {
        if (l.length() < FIM_DATA) {
            throw new IllegalArgumentException("registro 342 com menos de " + FIM_DATA + " posições");
        }
        var ocorrencia = new Ocorrencia(Integer.parseInt(l.substring(28, 30)),
                LocalDateTime.parse(l.substring(30, FIM_DATA), DATA), l.substring(FIM_DATA).strip());
        return new Registro(l.substring(3, 17).strip(), l.substring(17, 20).strip(), l.substring(20, 28).strip(),
                ocorrencia);
    }
}
