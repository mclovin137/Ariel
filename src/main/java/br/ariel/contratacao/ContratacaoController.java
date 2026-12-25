package br.ariel.contratacao;

import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.contratacao.dominio.Ranking;
import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Rota;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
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
@RequestMapping("/api")
class ContratacaoController {

    record PedidoCotacao(Long clienteId, @NotNull String ufOrigem, @NotNull String ufDestino,
                         @Max(1_000_000) long pesoKg, @Max(10_000_000) long cubagemDm3,
                         @Max(1_000_000_000_000L) long valorNotaCentavos, Ranking.Pesos pesos) {
    }

    record PedidoContratacao(@NotNull UUID cotacaoId, @NotNull Long transportadoraId,
                             @Size(max = 500) String justificativa, @NotNull @Size(max = 50) List<@NotNull NotaFiscal> notas) {
    }

    private final Contratacao contratacao;

    ContratacaoController(Contratacao contratacao) {
        this.contratacao = contratacao;
    }

    @PostMapping("/cotacoes")
    @ResponseStatus(HttpStatus.CREATED)
    Cotacao cotar(@Valid @RequestBody PedidoCotacao p) {
        return contratacao.cotar(p.clienteId(), new Rota(p.ufOrigem(), p.ufDestino()),
                new Carga(p.pesoKg(), p.cubagemDm3(), p.valorNotaCentavos()),
                p.pesos() == null ? Contratacao.PESOS_PADRAO : p.pesos());
    }

    @GetMapping("/cotacoes/{id}")
    Cotacao cotacao(@PathVariable UUID id) {
        return contratacao.cotacao(id).orElseThrow(ContratacaoController::naoEncontrado);
    }

    @GetMapping("/cotacoes/{id}/conferencia")
    List<Contratacao.Conferencia> conferir(@PathVariable UUID id) {
        return contratacao.conferir(cotacao(id));
    }

    @PostMapping("/embarques")
    @ResponseStatus(HttpStatus.CREATED)
    Embarque contratar(@Valid @RequestBody PedidoContratacao p) {
        return contratacao.contratar(cotacao(p.cotacaoId()), p.transportadoraId(), p.justificativa(), p.notas());
    }

    @GetMapping("/embarques")
    List<Embarque> embarques() {
        return contratacao.embarques();
    }

    @GetMapping("/embarques/busca")
    List<Embarque> buscar(@RequestParam(required = false) String chaveCte, @RequestParam(required = false) Long nota) {
        return contratacao.buscar(chaveCte, nota);
    }

    @GetMapping("/embarques/{id}")
    Embarque embarque(@PathVariable long id) {
        return contratacao.consultarEmbarque(id).orElseThrow(ContratacaoController::naoEncontrado);
    }

    @GetMapping("/embarques/{id}/cte.xml")
    ResponseEntity<String> cte(@PathVariable long id) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_XML).body(contratacao.xmlCte(embarque(id)));
    }

    private static ResponseStatusException naoEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
