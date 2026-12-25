package br.ariel.rastreamento.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.ariel.rastreamento.dominio.Ocorrencia;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class OcorenBuilderTest {

    private static final String LINHA = "342" + "12345678000195" + "001" + "00045678" + "05" + "241220261430";

    @Test
    void leNotaEOcorrencia() {
        var resultado = OcorenBuilder.ler("000CABECALHO\n" + LINHA + "ENTREGUE A MIRANDA  \n");
        var registro = resultado.registros().getFirst();
        assertEquals("12345678000195", registro.cnpjEmissor());
        assertEquals("001", registro.serieNota());
        assertEquals("00045678", registro.numeroNota());
        assertEquals("ENTREGUE A MIRANDA", registro.ocorrencia().descricao());
    }

    @Test
    void mesmoFatoPeloWebhookTemAMesmaChave() {
        var pelaApi = new Ocorrencia(5, LocalDateTime.of(2026, 12, 24, 14, 30, 47), "x");
        var peloArquivo = OcorenBuilder.ler(LINHA).registros().getFirst().ocorrencia();
        assertEquals(pelaApi.codigo(), peloArquivo.codigo());
        assertEquals(pelaApi.em(), peloArquivo.em());
    }

    @Test
    void linhaRuimNaoDerrubaAsOutrasNemSome() {
        String dataImpossivel = LINHA.replace("24122026", "31022026");
        var resultado = OcorenBuilder.ler(String.join("\n", "342curta", dataImpossivel, LINHA));
        assertEquals(1, resultado.registros().size());
        assertEquals(2, resultado.erros().size());
        assertEquals("linha 1: registro 342 com menos de 42 posições", resultado.erros().getFirst());
    }

    @Test
    void recusaCampoForaDoFormatoSemRepetirOConteudo() {
        assertEquals("linha 1: CNPJ fora do formato", erro(LINHA.replace("12345678000195", "<script>x</sc>")));
        assertEquals("linha 1: série fora do formato", erro(LINHA.replace("0195001", "0195   ")));
        assertEquals("linha 1: número da nota fora do formato", erro(LINHA.replace("00045678", "        ")));
        assertEquals("linha 1: código fora do formato", erro(LINHA.replace("4567805", "45678+5")));
        assertEquals("linha 1: data inválida", erro(LINHA.replace("24122026", "31022026")));
        assertEquals("linha 1: descrição fora do formato", erro(LINHA + "a\u001b[31m"));
        assertEquals("linha 1: registro 342 com mais de 300 posições", erro(LINHA + "x".repeat(300)));
        assertEquals("linha 1: tipo de registro inválido", erro(" " + LINHA));
    }

    @Test
    void aceitaArquivoComBom() {
        assertEquals(1, OcorenBuilder.ler("\uFEFF" + LINHA).registros().size());
    }

    private static String erro(String arquivo) {
        var resultado = OcorenBuilder.ler(arquivo);
        assertEquals(List.of(), resultado.registros());
        return resultado.erros().getFirst();
    }

    @Test
    void limitaOTamanhoDoArquivo() {
        assertThrows(IllegalArgumentException.class, () -> OcorenBuilder.ler("000\n".repeat(10_001)));
        assertEquals(new OcorenBuilder.Resultado(List.of(), List.of()), OcorenBuilder.ler(""));
    }
}
