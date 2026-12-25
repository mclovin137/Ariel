package br.ariel.rastreamento.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class SituacaoEmbarqueTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 24, 8, 0);

    @Test
    void qualquerOrdemDeChegadaDaOMesmoResultado() {
        var sorteio = new Random(42);
        for (int caso = 0; caso < 2_000; caso++) {
            var fatos = new ArrayList<Ocorrencia>();
            for (int i = 0; i < 1 + sorteio.nextInt(10); i++) {
                fatos.add(ocorrencia(sorteio.nextInt(9)));
            }
            var esperado = aplicar(fatos);
            fatos.addAll(List.copyOf(fatos));
            Collections.shuffle(fatos, sorteio);
            assertEquals(esperado, aplicar(fatos));
        }
    }

    @Test
    void pulaEtapasENaoRecua() {
        assertEquals(EstadoEmbarque.ENTREGUE, aplicar(List.of(ocorrencia(5), ocorrencia(1))).estado());
        assertTrue(EstadoEmbarque.ENTREGUE.encerrado());
        assertFalse(EstadoEmbarque.SAIU_PARA_ENTREGA.encerrado());
    }

    @Test
    void atrasoEAvariaMarcamSemMudarOEstado() {
        var situacao = aplicar(List.of(ocorrencia(0), ocorrencia(2), ocorrencia(3)));
        assertEquals(new SituacaoEmbarque(EstadoEmbarque.COLETADO, true, true, false), situacao);
    }

    @Test
    void codigoDesconhecidoVaiParaRevisao() {
        assertEquals(new SituacaoEmbarque(EstadoEmbarque.CRIADO, false, false, true),
                aplicar(List.of(ocorrencia(77))));
    }

    private static SituacaoEmbarque aplicar(List<Ocorrencia> fatos) {
        var situacao = SituacaoEmbarque.inicial();
        for (var fato : fatos) {
            situacao = situacao.aplicar(fato);
        }
        return situacao;
    }

    private static Ocorrencia ocorrencia(int codigo) {
        return new Ocorrencia(codigo, INICIO.plusHours(codigo), "");
    }
}
