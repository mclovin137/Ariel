package br.ariel.rastreamento.rest;

import br.ariel.comum.dto.PaginaDTO;
import br.ariel.rastreamento.actor.ConsultarLinhaDoTempoActor;
import br.ariel.rastreamento.actor.ImportarOcorenActor;
import br.ariel.rastreamento.actor.ListarEmRevisaoActor;
import br.ariel.rastreamento.dto.EmRevisaoDTO;
import br.ariel.rastreamento.dto.ImportacaoDTO;
import br.ariel.rastreamento.dto.LinhaDoTempoDTO;
import java.io.IOException;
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
@RequestMapping("/api/v1")
class RastreamentoREST {

    private final ConsultarLinhaDoTempoActor consultar;
    private final ListarEmRevisaoActor listarEmRevisao;
    private final ImportarOcorenActor importar;

    RastreamentoREST(ConsultarLinhaDoTempoActor consultar, ListarEmRevisaoActor listarEmRevisao,
                     ImportarOcorenActor importar) {
        this.consultar = consultar;
        this.listarEmRevisao = listarEmRevisao;
        this.importar = importar;
    }

    @GetMapping("/embarques/{id}/linha-do-tempo")
    ResponseEntity<LinhaDoTempoDTO> linhaDoTempo(@PathVariable long id, @RequestParam(required = false) String cursor,
                                                @RequestParam(required = false) Integer limite) {
        return ResponseEntity.of(consultar.executar(id, cursor, limite));
    }

    @GetMapping("/ocorrencias/revisao")
    @PreAuthorize("hasRole('OPERADOR')")
    PaginaDTO<EmRevisaoDTO> emRevisao(@RequestParam(required = false) String cursor,
                                      @RequestParam(required = false) Integer limite) {
        return listarEmRevisao.executar(cursor, limite);
    }

    /** O tamanho do arquivo é limitado pela configuração de multipart. */
    @PostMapping("/transportadoras/{id}/ocoren")
    @PreAuthorize("hasRole('OPERADOR')")
    ImportacaoDTO importar(@PathVariable long id, @RequestParam("arquivo") MultipartFile arquivo) throws IOException {
        return importar.executar(id, arquivo.getBytes());
    }
}
