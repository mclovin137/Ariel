package br.ariel.tarifacao.builder;

import br.ariel.tarifacao.dominio.FaixaPeso;
import br.ariel.tarifacao.dominio.FaixasPeso;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Faixas em CSV: {@code de_kg;ate_kg;valor_kg_centavos}. {@code ate_kg} vazio é a faixa sem limite. */
public final class FaixasCsvBuilder {

    public static final String CABECALHO = "de_kg;ate_kg;valor_kg_centavos";
    private static final int MAX_LINHAS = 1_000;

    private FaixasCsvBuilder() {
    }

    public static FaixasPeso importar(String csv) {
        var linhas = csv.strip().lines().toList();
        if (linhas.isEmpty() || !linhas.getFirst().strip().equals(CABECALHO)) {
            throw new IllegalArgumentException("linha 1: cabeçalho esperado " + CABECALHO);
        }
        if (linhas.size() > MAX_LINHAS) {
            throw new IllegalArgumentException("arquivo com mais de " + MAX_LINHAS + " linhas");
        }
        List<FaixaPeso> faixas = new ArrayList<>();
        for (int i = 1; i < linhas.size(); i++) {
            faixas.add(ler(i + 1, linhas.get(i)));
        }
        return new FaixasPeso(faixas);
    }

    public static String exportar(FaixasPeso faixas) {
        return faixas.itens().stream()
                .map(f -> f.deKg() + ";" + (f.ateKg() == null ? "" : f.ateKg()) + ";" + f.valorKgCentavos())
                .collect(Collectors.joining("\n", CABECALHO + "\n", "\n"));
    }

    private static FaixaPeso ler(int numero, String linha) {
        var colunas = linha.split(";", -1);
        if (colunas.length != 3) {
            throw new IllegalArgumentException("linha " + numero + ": esperadas 3 colunas, vieram " + colunas.length);
        }
        try {
            Long ate = colunas[1].isBlank() ? null : Long.valueOf(colunas[1].strip());
            return new FaixaPeso(Long.parseLong(colunas[0].strip()), ate, Long.parseLong(colunas[2].strip()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("linha " + numero + ": valor não é um número inteiro", e);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("linha " + numero + ": " + e.getMessage(), e);
        }
    }
}
