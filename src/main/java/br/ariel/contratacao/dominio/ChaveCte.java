package br.ariel.contratacao.dominio;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Chave de acesso do CT-e: 43 posições e um dígito verificador. O CNPJ é o da transportadora e pode ter letras;
 * por isso a chave é texto.
 */
public record ChaveCte(String valor) {

    private static final String MODELO_CTE = "57";
    private static final String EMISSAO_NORMAL = "1";
    private static final Pattern FORMATO = Pattern.compile("\\d{6}[0-9A-Z]{12}\\d{26}");
    private static final Pattern CNPJ = Pattern.compile("[0-9A-Z]{12}\\d{2}");

    public ChaveCte {
        if (valor == null || !FORMATO.matcher(valor).matches()) {
            throw new IllegalArgumentException("chave do CT-e fora do formato de 44 posições");
        }
        if (valor.charAt(43) - '0' != digitoVerificador(valor.substring(0, 43))) {
            throw new IllegalArgumentException("dígito verificador da chave do CT-e não confere");
        }
    }

    /** cUF(2) AAMM(4) CNPJ(14) modelo(2) série(3) número(9) tpEmis(1) código(8) + DV. */
    public static ChaveCte gerar(int codigoUf, YearMonth emissao, String cnpjTransportadora, int serie, long numero,
                                 int codigo) {
        if (!CNPJ.matcher(cnpjTransportadora).matches()) {
            throw new IllegalArgumentException("CNPJ deve ter 14 posições, sem pontuação");
        }
        String base = digitos(codigoUf, 2) + emissao.format(DateTimeFormatter.ofPattern("yyMM")) + cnpjTransportadora
                + MODELO_CTE + digitos(serie, 3) + digitos(numero, 9) + EMISSAO_NORMAL + digitos(codigo, 8);
        return new ChaveCte(base + digitoVerificador(base));
    }

    private static String digitos(long valor, int tamanho) {
        String texto = String.format(Locale.ROOT, "%0" + tamanho + "d", valor);
        if (valor < 0 || texto.length() != tamanho) {
            throw new IllegalArgumentException("valor não cabe em " + tamanho + " dígitos: " + valor);
        }
        return texto;
    }

    /** Módulo 11, pesos 2 a 9 da direita para a esquerda. Letras valem o código ASCII menos 48. */
    private static int digitoVerificador(String base) {
        int soma = 0;
        int peso = 2;
        for (int i = base.length() - 1; i >= 0; i--) {
            soma += (base.charAt(i) - '0') * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
