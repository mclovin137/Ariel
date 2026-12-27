package br.ariel.tarifacao.rest;

import br.ariel.comum.dto.PaginaDTO;
import br.ariel.tarifacao.actor.CriarRascunhoActor;
import br.ariel.tarifacao.actor.CriarTransportadoraActor;
import br.ariel.tarifacao.actor.ExportarFaixasActor;
import br.ariel.tarifacao.actor.ListarTabelasActor;
import br.ariel.tarifacao.actor.ListarTransportadorasActor;
import br.ariel.tarifacao.actor.PublicarTabelaActor;
import br.ariel.tarifacao.dto.CriadoDTO;
import br.ariel.tarifacao.dto.NovaTabelaDTO;
import br.ariel.tarifacao.dto.NovaTransportadoraDTO;
import br.ariel.tarifacao.dto.ResumoDaTabelaDTO;
import br.ariel.tarifacao.dto.TransportadoraDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('OPERADOR')")
class TarifacaoREST {

    private final ListarTransportadorasActor listarTransportadoras;
    private final CriarTransportadoraActor criarTransportadora;
    private final ListarTabelasActor listarTabelas;
    private final CriarRascunhoActor criarRascunho;
    private final PublicarTabelaActor publicar;
    private final ExportarFaixasActor exportar;

    TarifacaoREST(ListarTransportadorasActor listarTransportadoras, CriarTransportadoraActor criarTransportadora,
                  ListarTabelasActor listarTabelas, CriarRascunhoActor criarRascunho, PublicarTabelaActor publicar,
                  ExportarFaixasActor exportar) {
        this.listarTransportadoras = listarTransportadoras;
        this.criarTransportadora = criarTransportadora;
        this.listarTabelas = listarTabelas;
        this.criarRascunho = criarRascunho;
        this.publicar = publicar;
        this.exportar = exportar;
    }

    @GetMapping("/transportadoras")
    PaginaDTO<TransportadoraDTO> transportadoras(@RequestParam(required = false) String cursor,
                                                 @RequestParam(required = false) Integer limite) {
        return listarTransportadoras.executar(cursor, limite);
    }

    @PostMapping("/transportadoras")
    @ResponseStatus(HttpStatus.CREATED)
    CriadoDTO criar(@Valid @RequestBody NovaTransportadoraDTO nova) {
        return new CriadoDTO(criarTransportadora.executar(nova.cnpj(), nova.nome()));
    }

    @GetMapping("/tabelas")
    PaginaDTO<ResumoDaTabelaDTO> tabelas(@RequestParam(required = false) String cursor,
                                         @RequestParam(required = false) Integer limite) {
        return listarTabelas.executar(cursor, limite);
    }

    @PostMapping("/tabelas")
    @ResponseStatus(HttpStatus.CREATED)
    CriadoDTO criar(@Valid @RequestBody NovaTabelaDTO nova) {
        return new CriadoDTO(criarRascunho.executar(nova));
    }

    @PostMapping("/tabelas/{id}/publicacao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void publicar(@PathVariable long id) {
        publicar.executar(id);
    }

    @GetMapping(value = "/tabelas/{id}/faixas.csv", produces = "text/csv;charset=UTF-8")
    ResponseEntity<String> exportar(@PathVariable long id) {
        return ResponseEntity.of(exportar.executar(id));
    }
}
