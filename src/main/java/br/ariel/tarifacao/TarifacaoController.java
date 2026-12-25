package br.ariel.tarifacao;

import br.ariel.tarifacao.builder.FaixasCsvBuilder;
import br.ariel.tarifacao.dominio.Condicoes;
import br.ariel.tarifacao.dominio.ResumoDaTabela;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.Transportadora;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('OPERADOR')")
class TarifacaoController {

    record NovaTransportadora(@NotBlank @Pattern(regexp = "[0-9A-Z]{12}[0-9]{2}") String cnpj,
                              @NotBlank @Size(max = 60) String nome) {
    }

    record NovaTabela(@NotNull Long transportadoraId, @NotBlank String ufOrigem, @NotBlank String ufDestino,
                      @NotNull LocalDate inicio, @NotNull Condicoes condicoes,
                      @NotBlank @Size(max = 100_000) String faixasCsv) {
    }

    record Criado(long id) {
    }

    private final Tarifacao tarifacao;

    TarifacaoController(Tarifacao tarifacao) {
        this.tarifacao = tarifacao;
    }

    @GetMapping("/transportadoras")
    List<Transportadora> transportadoras() {
        return tarifacao.transportadoras();
    }

    @PostMapping("/transportadoras")
    @ResponseStatus(HttpStatus.CREATED)
    Criado criar(@Valid @RequestBody NovaTransportadora nova) {
        return new Criado(tarifacao.criarTransportadora(nova.cnpj(), nova.nome()));
    }

    @GetMapping("/tabelas")
    List<ResumoDaTabela> tabelas() {
        return tarifacao.tabelas();
    }

    @PostMapping("/tabelas")
    @ResponseStatus(HttpStatus.CREATED)
    Criado criar(@Valid @RequestBody NovaTabela nova) {
        return new Criado(tarifacao.criarRascunho(nova.transportadoraId(), new Rota(nova.ufOrigem(), nova.ufDestino()),
                nova.inicio(), nova.condicoes(), FaixasCsvBuilder.importar(nova.faixasCsv())));
    }

    @PostMapping("/tabelas/{id}/publicacao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void publicar(@PathVariable long id) {
        tarifacao.publicar(id);
    }

    @GetMapping(value = "/tabelas/{id}/faixas.csv", produces = "text/csv;charset=UTF-8")
    ResponseEntity<String> exportar(@PathVariable long id) {
        return ResponseEntity.of(tarifacao.tabela(id).map(t -> FaixasCsvBuilder.exportar(t.faixas())));
    }
}
