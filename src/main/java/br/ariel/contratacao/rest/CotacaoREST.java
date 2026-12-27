package br.ariel.contratacao.rest;

import br.ariel.contratacao.actor.ConferirCotacaoActor;
import br.ariel.contratacao.actor.ConsultarCotacaoActor;
import br.ariel.contratacao.actor.CotarActor;
import br.ariel.contratacao.dto.ConferenciaDTO;
import br.ariel.contratacao.dto.CotacaoDTO;
import br.ariel.contratacao.dto.NovaCotacaoDTO;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/cotacoes")
class CotacaoREST {

    private final CotarActor cotar;
    private final ConsultarCotacaoActor consultar;
    private final ConferirCotacaoActor conferir;

    CotacaoREST(CotarActor cotar, ConsultarCotacaoActor consultar, ConferirCotacaoActor conferir) {
        this.cotar = cotar;
        this.consultar = consultar;
        this.conferir = conferir;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CotacaoDTO cotar(@Valid @RequestBody NovaCotacaoDTO nova) {
        return cotar.executar(nova);
    }

    @GetMapping("/{id}")
    CotacaoDTO cotacao(@PathVariable UUID id) {
        return consultar.executar(id).orElseThrow(CotacaoREST::naoEncontrada);
    }

    @GetMapping("/{id}/conferencia")
    List<ConferenciaDTO> conferir(@PathVariable UUID id) {
        return conferir.executar(id).orElseThrow(CotacaoREST::naoEncontrada);
    }

    private static ResponseStatusException naoEncontrada() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
