package br.ariel.comum.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class PaginaTest {

    @Test
    void soTemProximaQuandoSobrouItem() {
        var cheia = Pagina.de(List.of(7L, 8L, 9L), new Limite(2), n -> n);
        assertEquals(List.of(7L, 8L), cheia.itens());
        assertEquals("8", cheia.proximo());
        assertNull(Pagina.de(List.of(7L, 8L), new Limite(2), n -> n).proximo());
        assertNull(Pagina.de(List.<Long>of(), new Limite(2), n -> n).proximo());
    }

    @Test
    void limiteTemPadraoEMaximo() {
        assertEquals(50, Limite.de(null).itens());
        assertEquals(201, Limite.de(200).comSobra());
        assertThrows(IllegalArgumentException.class, () -> Limite.de(201));
        assertThrows(IllegalArgumentException.class, () -> Limite.de(0));
    }

    @Test
    void cursorEstranhoERecusado() {
        assertNull(CursorNumerico.ler(null));
        assertEquals(12L, CursorNumerico.ler("12"));
        assertThrows(IllegalArgumentException.class, () -> CursorNumerico.ler("1 or 1=1"));
    }
}
