package br.ariel.tarifacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.ariel.tarifacao.builder.FaixasCsvBuilder;
import br.ariel.tarifacao.dominio.FaixaPeso;
import br.ariel.tarifacao.dominio.FaixasInvalidasException;
import br.ariel.tarifacao.dominio.FaixasPeso;
import java.util.List;
import org.junit.jupiter.api.Test;

class FaixasPesoTest {

    @Test
    void recusaBuracoComOIntervaloQueFalta() {
        assertEquals("falta uma faixa de 100 a 200 kg",
                erro(new FaixaPeso(0, 100L, 9), new FaixaPeso(200, null, 8)));
    }

    @Test
    void recusaSobreposicao() {
        assertEquals("a faixa que começa em 90 kg se sobrepõe à anterior",
                erro(new FaixaPeso(0, 100L, 9), new FaixaPeso(90, null, 8)));
        assertEquals("a faixa que começa em 50 kg se sobrepõe à anterior",
                erro(new FaixaPeso(0, null, 9), new FaixaPeso(50, 60L, 8)));
    }

    @Test
    void recusaInicioAcimaDeZeroEFimLimitado() {
        assertEquals("falta uma faixa de 0 a 10 kg; falta uma faixa acima de 20 kg", erro(new FaixaPeso(10, 20L, 9)));
        assertEquals("a tabela não tem faixas de peso", erro());
    }

    @Test
    void recusaFaixaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> new FaixaPeso(-1, null, 1));
        assertThrows(IllegalArgumentException.class, () -> new FaixaPeso(10, 10L, 1));
        assertThrows(IllegalArgumentException.class, () -> new FaixaPeso(0, null, 0));
    }

    @Test
    void csvVaiEVolta() {
        assertEquals(TabelasDeTeste.faixas(), FaixasCsvBuilder.importar(FaixasCsvBuilder.exportar(TabelasDeTeste.faixas())));
    }

    @Test
    void csvApontaALinhaComErro() {
        assertEquals("linha 2: valor não é um número inteiro", erroCsv(FaixasCsvBuilder.CABECALHO + "\n0;;abc"));
        assertEquals("linha 2: esperadas 3 colunas, vieram 2", erroCsv(FaixasCsvBuilder.CABECALHO + "\n0;95"));
        assertEquals("linha 2: valor por kg deve ser maior que zero", erroCsv(FaixasCsvBuilder.CABECALHO + "\n0;;0"));
        assertEquals("linha 1: cabeçalho esperado de_kg;ate_kg;valor_kg_centavos", erroCsv("0;;95"));
        assertEquals("arquivo com mais de 1000 linhas", erroCsv(FaixasCsvBuilder.CABECALHO + "\n0;;1".repeat(1_000)));
    }

    private static String erro(FaixaPeso... faixas) {
        return assertThrows(FaixasInvalidasException.class, () -> new FaixasPeso(List.of(faixas))).getMessage();
    }

    private static String erroCsv(String csv) {
        return assertThrows(IllegalArgumentException.class, () -> FaixasCsvBuilder.importar(csv)).getMessage();
    }
}
