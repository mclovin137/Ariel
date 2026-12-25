package br.ariel.roteirizacao.integracao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ariel.roteirizacao.builder.RotaBuilder;
import br.ariel.roteirizacao.dominio.Cidade;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MapaRealTest {

    /** Uma rodovia em L, desenhada à mão no formato do OpenStreetMap. */
    private static final String OSM = """
            <?xml version="1.0" encoding="UTF-8"?>
            <osm version="0.6">
              <node id="1" lat="-16.60" lon="-49.20"/>
              <node id="2" lat="-16.60" lon="-49.10"/>
              <node id="3" lat="-16.50" lon="-49.10"/>
              <way id="10"><nd ref="1"/><nd ref="2"/><nd ref="3"/><tag k="highway" v="primary"/></way>
            </osm>
            """;

    @Test
    void segueAEstradaENaoALinhaReta(@TempDir Path pasta) throws Exception {
        var extrato = Files.writeString(pasta.resolve("mapa.osm"), OSM);
        try (var mapa = new MapaReal(extrato, pasta.resolve("grafo"), 0)) {
            var a = new Cidade("A", "A", -16.60, -49.20);
            var b = new Cidade("B", "B", -16.50, -49.10);
            var trajeto = mapa.entre(a, b).orElseThrow();
            assertEquals(21_800, trajeto.metros(), 200);
            assertTrue(trajeto.metros() > a.metrosAte(b) * 1.3);
            assertEquals(3, trajeto.pontos().size());
            assertTrue(trajeto.segundos() > 0);
            assertEquals(trajeto.pontos(), new RotaBuilder().resposta(trajeto).pontos());
            assertTrue(mapa.entre(a, new Cidade("C", "C", 0, 0)).isEmpty());
        }
    }
}
