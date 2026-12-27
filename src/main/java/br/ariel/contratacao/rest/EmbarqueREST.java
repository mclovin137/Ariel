package br.ariel.contratacao.rest;

import br.ariel.comum.dto.PaginaDTO;
import br.ariel.contratacao.actor.BaixarCteActor;
import br.ariel.contratacao.actor.BuscarEmbarquesActor;
import br.ariel.contratacao.actor.ConsultarEmbarqueActor;
import br.ariel.contratacao.actor.ContratarActor;
import br.ariel.contratacao.actor.ListarEmbarquesActor;
import br.ariel.contratacao.dto.EmbarqueDTO;
import br.ariel.contratacao.dto.NovaContratacaoDTO;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/embarques")
class EmbarqueREST {

    private final ContratarActor contratar;
    private final ListarEmbarquesActor listar;
    private final BuscarEmbarquesActor buscar;
    private final ConsultarEmbarqueActor consultar;
    private final BaixarCteActor baixarCte;

    EmbarqueREST(ContratarActor contratar, ListarEmbarquesActor listar, BuscarEmbarquesActor buscar,
                 ConsultarEmbarqueActor consultar, BaixarCteActor baixarCte) {
        this.contratar = contratar;
        this.listar = listar;
        this.buscar = buscar;
        this.consultar = consultar;
        this.baixarCte = baixarCte;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EmbarqueDTO contratar(@Valid @RequestBody NovaContratacaoDTO nova) {
        return contratar.executar(nova).orElseThrow(EmbarqueREST::naoEncontrado);
    }

    @GetMapping
    PaginaDTO<EmbarqueDTO> embarques(@RequestParam(required = false) String cursor,
                                     @RequestParam(required = false) Integer limite) {
        return listar.executar(cursor, limite);
    }

    @GetMapping("/busca")
    PaginaDTO<EmbarqueDTO> buscar(@RequestParam(required = false) String chaveCte, @RequestParam(required = false) Long nota,
                                  @RequestParam(required = false) String cursor,
                                  @RequestParam(required = false) Integer limite) {
        return buscar.executar(chaveCte, nota, cursor, limite);
    }

    @GetMapping("/{id}")
    EmbarqueDTO embarque(@PathVariable long id) {
        return consultar.executar(id).orElseThrow(EmbarqueREST::naoEncontrado);
    }

    @GetMapping("/{id}/cte.xml")
    @ApiResponse(responseCode = "200", content = @Content(mediaType = MediaType.APPLICATION_XML_VALUE,
            schema = @Schema(type = "string")))
    ResponseEntity<String> cte(@PathVariable long id) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML)
                .body(baixarCte.executar(id).orElseThrow(EmbarqueREST::naoEncontrado));
    }

    private static ResponseStatusException naoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
