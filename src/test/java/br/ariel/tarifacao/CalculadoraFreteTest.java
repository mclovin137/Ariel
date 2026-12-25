package br.ariel.tarifacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ariel.tarifacao.dominio.CalculadoraFrete;
import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.FaixaPeso;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.ItemFrete;
import br.ariel.tarifacao.dominio.TabelaFrete;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CalculadoraFreteTest {

    private final CalculadoraFrete calculadora = new CalculadoraFrete();

    @Test
    void detalhaCadaComponente() {
        var frete = calculadora.calcular(new Carga(380, 800, 4_500_000), TabelasDeTeste.ventania());

        assertEquals(List.of(new ItemFrete("frete peso", 29_640), new ItemFrete("ad valorem", 13_500),
                new ItemFrete("GRIS", 6_750), new ItemFrete("pedágio", 1_800)), frete.itens());
        assertEquals(51_690, frete.totalCentavos());
    }

    @Test
    void pesoCubadoPrevaleceQuandoMaior() {
        assertEquals(301, new Carga(100, 1_001, 0).pesoTaxadoKg());
        assertEquals(400, new Carga(400, 1_001, 0).pesoTaxadoKg());
    }

    @Test
    void pesoDeCorteCobraAFaixaSeguinteQuandoSaiMaisBarata() {
        assertEquals(7_800, TabelasDeTeste.faixas().valorCentavos(99));
        assertEquals(7_800, TabelasDeTeste.faixas().valorCentavos(100));
        assertEquals(950, TabelasDeTeste.faixas().valorCentavos(10));
    }

    @Test
    void completaAteOFreteMinimo() {
        var frete = calculadora.calcular(new Carga(1, 0, 0), TabelasDeTeste.ventania());

        assertEquals(9_000, frete.totalCentavos());
        assertEquals(new ItemFrete("complemento do mínimo", 8_455), frete.itens().getLast());
    }

    @Test
    void somaTdeQuandoATabelaTem() {
        var tabela = new TabelaFrete(1, 1, TabelasDeTeste.faixas(), 0, 0, 0, 0, 5_000, 1);
        assertEquals(5_950, calculadora.calcular(new Carga(10, 0, 0), tabela).totalCentavos());
    }

    @Test
    void propriedadesValemParaTabelasSorteadas() {
        var sorteio = new Random(20_261_224);
        for (int caso = 0; caso < 2_000; caso++) {
            var tabela = sortearTabela(sorteio);
            long nota = sorteio.nextLong(30_000_000);
            long cubagem = sorteio.nextLong(3_000);
            long anterior = 0;
            for (long peso = 1; peso <= 5_000; peso += 1 + sorteio.nextInt(40)) {
                var frete = calculadora.calcular(new Carga(peso, cubagem, nota), tabela);
                assertTrue(frete.totalCentavos() >= tabela.freteMinimoCentavos(), "abaixo do mínimo");
                assertTrue(frete.totalCentavos() >= anterior, "mais peso custou menos em " + peso + " kg: " + tabela);
                assertEquals(frete.totalCentavos(), frete.itens().stream().mapToLong(ItemFrete::centavos).sum());
                anterior = frete.totalCentavos();
            }
        }
    }

    @Test
    void nenhumaInversaoEntre1E5000Kg() {
        long anterior = 0;
        for (long peso = 1; peso <= 5_000; peso++) {
            long total = calculadora.calcular(new Carga(peso, 0, 0), TabelasDeTeste.ventania()).totalCentavos();
            assertTrue(total >= anterior, "inversão em " + peso + " kg");
            anterior = total;
        }
    }

    @Test
    void recusaEstouroEmVezDeCalcularErrado() {
        var carga = new Carga(1, 0, Long.MAX_VALUE);
        assertThrows(ArithmeticException.class, () -> calculadora.calcular(carga, TabelasDeTeste.ventania()));
    }

    @Test
    void recusaCargaETabelaInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> new Carga(0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Carga(1, -1, 0));
        var faixas = TabelasDeTeste.faixas();
        assertThrows(IllegalArgumentException.class, () -> new TabelaFrete(1, 1, faixas, -1, 0, 0, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new TabelaFrete(1, 1, faixas, 0, 0, 0, 0, 0, 0));
    }

    private static TabelaFrete sortearTabela(Random sorteio) {
        var faixas = new ArrayList<FaixaPeso>();
        long inicio = 0;
        int quantidade = 1 + sorteio.nextInt(6);
        for (int i = 0; i < quantidade; i++) {
            Long fim = i == quantidade - 1 ? null : inicio + 1 + sorteio.nextInt(1_500);
            faixas.add(new FaixaPeso(inicio, fim, 1 + sorteio.nextInt(300)));
            inicio = fim == null ? inicio : fim;
        }
        return new TabelaFrete(1, 1, new FaixasPeso(faixas), sorteio.nextInt(20_000), sorteio.nextInt(100),
                sorteio.nextInt(100), sorteio.nextInt(900), sorteio.nextInt(2) * 3_000L, 1 + sorteio.nextInt(9));
    }
}
