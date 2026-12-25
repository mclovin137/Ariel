package br.ariel.rastreamento.builder;

import br.ariel.rastreamento.dominio.Ocorrencia;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Arquivo OCOREN de largura fixa (layout simplificado do caderno). Só o registro 342 traz ocorrência. */
public final class OcorenBuilder {

    /** O arquivo identifica a nota fiscal, não o CT-e; quem liga nota e embarque é a contratação. */
    public record Registro(String cnpjEmissor, String serieNota, String numeroNota, Ocorrencia ocorrencia) {
    }

    /** Linhas recusadas são devolvidas, nunca descartadas. */
    public record Resultado(List<Registro> registros, List<String> erros) {
    }

    private static final String REGISTRO_OCORRENCIA = "342";
    private static final int FIM_DATA = 42;
    private static final int MAX_LINHAS = 10_000;
    private static final int MAX_COLUNAS = 300;
    private static final Pattern TIPO_REGISTRO = Pattern.compile("[0-9]{3}.*");
    private static final Pattern CNPJ = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");
    private static final Pattern SERIE = Pattern.compile("[0-9A-Z]{1,3}");
    private static final Pattern NOTA = Pattern.compile("[0-9]{8}");
    private static final Pattern CODIGO = Pattern.compile("[0-9]{2}");
    private static final Pattern DESCRICAO = Pattern.compile("\\P{Cntrl}*");
    private static final DateTimeFormatter DATA =
            DateTimeFormatter.ofPattern("ddMMuuuuHHmm").withResolverStyle(ResolverStyle.STRICT);

    private OcorenBuilder() {
    }

    public static Resultado ler(String arquivo) {
        var linhas = arquivo.lines().limit(MAX_LINHAS + 1L).toList();
        if (linhas.size() > MAX_LINHAS) {
            throw new IllegalArgumentException("OCOREN com mais de " + MAX_LINHAS + " linhas");
        }
        var registros = new ArrayList<Registro>();
        var erros = new ArrayList<String>();
        for (int i = 0; i < linhas.size(); i++) {
            String linha = i == 0 ? linhas.get(i).replaceFirst("^\\uFEFF", "") : linhas.get(i);
            try {
                if (linha.startsWith(REGISTRO_OCORRENCIA)) {
                    registros.add(registro(linha));
                } else if (!linha.isBlank() && !TIPO_REGISTRO.matcher(linha).matches()) {
                    erros.add("linha " + (i + 1) + ": tipo de registro inválido");
                }
            } catch (IllegalArgumentException e) {
                erros.add("linha " + (i + 1) + ": " + e.getMessage());
            }
        }
        return new Resultado(List.copyOf(registros), List.copyOf(erros));
    }

    private static Registro registro(String l) {
        if (l.length() < FIM_DATA) {
            throw new IllegalArgumentException("registro 342 com menos de " + FIM_DATA + " posições");
        }
        if (l.length() > MAX_COLUNAS) {
            throw new IllegalArgumentException("registro 342 com mais de " + MAX_COLUNAS + " posições");
        }
        int codigo = Integer.parseInt(campo("código", CODIGO, l.substring(28, 30)));
        String descricao = campo("descrição", DESCRICAO, l.substring(FIM_DATA).strip());
        return new Registro(campo("CNPJ", CNPJ, l.substring(3, 17)), campo("série", SERIE, l.substring(17, 20).strip()),
                campo("número da nota", NOTA, l.substring(20, 28)), new Ocorrencia(codigo, data(l), descricao));
    }

    /** As mensagens nunca repetem o conteúdo recebido, que pode ir parar em log ou tela. */
    private static String campo(String nome, Pattern formato, String valor) {
        if (!formato.matcher(valor).matches()) {
            throw new IllegalArgumentException(nome + " fora do formato");
        }
        return valor;
    }

    private static LocalDateTime data(String l) {
        try {
            return LocalDateTime.parse(l.substring(30, FIM_DATA), DATA);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("data inválida", e);
        }
    }
}
