package br.ariel.contratacao.dominio;

/** Identificação da nota, que é o que o OCOREN informa. */
public record NotaFiscal(String cnpjEmissor, int serie, long numero) {

    public NotaFiscal {
        if (cnpjEmissor == null || !cnpjEmissor.matches("[0-9A-Z]{12}[0-9]{2}")) {
            throw new IllegalArgumentException("CNPJ do emissor da nota inválido");
        }
        if (serie < 0 || serie > 999 || numero < 1 || numero > 999_999_999) {
            throw new IllegalArgumentException("série ou número da nota fora do intervalo");
        }
    }
}
