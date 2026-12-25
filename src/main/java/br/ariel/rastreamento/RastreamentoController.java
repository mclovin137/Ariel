package br.ariel.rastreamento;

import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.rastreamento.builder.OcorenBuilder;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.RecebimentoEmRevisao;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
class RastreamentoController {

    record Importacao(int aceitas, int repetidas, int emRevisao, List<String> erros) {
    }

    private final Rastreamento rastreamento;

    RastreamentoController(Rastreamento rastreamento) {
        this.rastreamento = rastreamento;
    }

    @GetMapping("/embarques/{id}/linha-do-tempo")
    ResponseEntity<Rastreamento.LinhaDoTempo> linhaDoTempo(@PathVariable long id) {
        return ResponseEntity.of(rastreamento.linhaDoTempo(id));
    }

    @GetMapping("/ocorrencias/revisao")
    @PreAuthorize("hasRole('OPERADOR')")
    List<RecebimentoEmRevisao> emRevisao() {
        return rastreamento.emRevisao();
    }

    /** O tamanho do arquivo é limitado pela configuração de multipart. */
    @PostMapping("/transportadoras/{id}/ocoren")
    @PreAuthorize("hasRole('OPERADOR')")
    Importacao importar(@PathVariable long id, @RequestParam("arquivo") MultipartFile arquivo)
            throws java.io.IOException {
        String texto = new String(arquivo.getBytes(), StandardCharsets.UTF_8);
        long recebimento = rastreamento.receber(CanalDeEntrada.OCOREN, id, texto);
        var lido = OcorenBuilder.ler(texto);
        var erros = new ArrayList<>(lido.erros());
        int aceitas = 0;
        int repetidas = 0;
        int revisao = 0;
        for (var r : lido.registros()) {
            NotaFiscal nota;
            try {
                nota = new NotaFiscal(r.cnpjEmissor(), Integer.parseInt(r.serieNota()), Long.parseLong(r.numeroNota()));
            } catch (IllegalArgumentException e) {
                erros.add("nota " + r.numeroNota() + ": série ou número inválido");
                continue;
            }
            switch (rastreamento.registrarPorNota(recebimento, id, nota, r.ocorrencia())) {
                case ACEITO -> aceitas++;
                case REPETIDO -> repetidas++;
                case REVISAO -> {
                    revisao++;
                    erros.add("nota " + r.numeroNota() + ": não encontrada ou com código desconhecido");
                }
            }
        }
        if (!erros.isEmpty()) {
            rastreamento.mandarParaRevisao(recebimento, String.join("; ", erros.subList(0, Math.min(20, erros.size()))));
        }
        return new Importacao(aceitas, repetidas, revisao, erros);
    }
}
