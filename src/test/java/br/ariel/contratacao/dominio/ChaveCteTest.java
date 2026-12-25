package br.ariel.contratacao.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class ChaveCteTest {

    private static final YearMonth OUTUBRO = YearMonth.of(2026, 10);

    @Test
    void montaAsPosicoesEODigito() {
        var chave = ChaveCte.gerar(52, OUTUBRO, "12345678000195", 1, 1_234, 40_028_922);
        assertEquals("5226101234567800019557001000001234140028922", chave.valor().substring(0, 43));
        assertEquals(chave, new ChaveCte(chave.valor()));
    }

    @Test
    void aceitaCnpjComLetras() {
        var chave = ChaveCte.gerar(52, OUTUBRO, "12ABC34501DE35", 1, 1, 1);
        assertEquals("12ABC34501DE35", chave.valor().substring(6, 20));
        // Calculado à mão no teste, sem reutilizar o código de produção.
        int soma = 0;
        for (int i = 0; i < 43; i++) {
            soma += (chave.valor().charAt(i) - 48) * (2 + (42 - i) % 8);
        }
        int esperado = soma % 11 < 2 ? 0 : 11 - soma % 11;
        assertEquals(esperado, chave.valor().charAt(43) - '0');
    }

    @Test
    void recusaDigitoTrocadoEFormatoErrado() {
        String certa = ChaveCte.gerar(52, OUTUBRO, "12345678000195", 1, 1, 1).valor();
        char outro = certa.charAt(43) == '9' ? '0' : (char) (certa.charAt(43) + 1);
        assertThrows(IllegalArgumentException.class, () -> new ChaveCte(certa.substring(0, 43) + outro));
        assertThrows(IllegalArgumentException.class, () -> new ChaveCte("123"));
        assertThrows(IllegalArgumentException.class, () -> new ChaveCte(null));
    }

    @Test
    void recusaCampoQueNaoCabe() {
        assertThrows(IllegalArgumentException.class, () -> ChaveCte.gerar(52, OUTUBRO, "12345678000195", 1_000, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> ChaveCte.gerar(52, OUTUBRO, "12.345.678/0001", 1, 1, 1));
    }
}
