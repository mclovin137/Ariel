package br.ariel.contratacao.integracao;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ariel.acesso.dominio.Cliente;
import br.ariel.contratacao.dominio.DadosDoCte;
import br.ariel.contratacao.dominio.Uf;
import br.ariel.tarifacao.dominio.Calendario;
import br.ariel.tarifacao.dominio.Transportadora;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

class EmissorCteTest {

    private static final ZonedDateTime EMISSAO = ZonedDateTime.of(2026, 12, 24, 10, 0, 0, 0, Calendario.FUSO);

    @Test
    void xmlPassaNoEsquemaOficialParaTodasAsUfsComCnpjAlfanumerico() throws Exception {
        var emissor = new EmissorCte();
        for (var uf : Uf.values()) {
            var cte = emissor.emitir(dados("12ABC34501DE35", uf, Uf.SP));
            assertDoesNotThrow(() -> emissor.validar(cte.xml()));
            assertTrue(cte.xml().contains("Id=\"CTe" + cte.chave().valor() + "\""));
            assertEquals("12ABC34501DE35", cte.chave().valor().substring(6, 20));
        }
    }

    @Test
    void esquemaRecusaXmlAlteradoEEntidadeExterna() throws Exception {
        var emissor = new EmissorCte();
        String xml = emissor.emitir(dados("12345678000195", Uf.GO, Uf.GO)).xml();
        assertThrows(IllegalStateException.class, () -> emissor.validar(xml.replace("<CFOP>5353</CFOP>", "")));
        assertThrows(IllegalStateException.class, () -> emissor.validar(
                "<!DOCTYPE x SYSTEM \"http://exemplo.invalid/x.dtd\">" + xml));
    }

    private static DadosDoCte dados(String cnpj, Uf origem, Uf destino) {
        return new DadosDoCte(new Transportadora(1, cnpj, "Ventania"),
                new Cliente(1, "98ZYX76501DE10", "Loja"), origem, destino, 51_690, 380, 4_500_000, 7, EMISSAO);
    }
}
