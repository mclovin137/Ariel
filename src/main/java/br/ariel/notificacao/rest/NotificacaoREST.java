package br.ariel.notificacao.rest;

import br.ariel.comum.dto.PaginaDTO;
import br.ariel.notificacao.actor.ConfigurarPreferenciasActor;
import br.ariel.notificacao.actor.ListarAvisosActor;
import br.ariel.notificacao.actor.ListarPreferenciasActor;
import br.ariel.notificacao.dto.AvisoDTO;
import br.ariel.notificacao.dto.PreferenciaDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class NotificacaoREST {

    private final ListarPreferenciasActor listarPreferencias;
    private final ConfigurarPreferenciasActor configurar;
    private final ListarAvisosActor listarAvisos;

    NotificacaoREST(ListarPreferenciasActor listarPreferencias, ConfigurarPreferenciasActor configurar,
                    ListarAvisosActor listarAvisos) {
        this.listarPreferencias = listarPreferencias;
        this.configurar = configurar;
        this.listarAvisos = listarAvisos;
    }

    @GetMapping("/preferencias")
    List<PreferenciaDTO> preferencias(@RequestParam(required = false) Long clienteId) {
        return listarPreferencias.executar(clienteId);
    }

    @PutMapping("/preferencias")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void configurar(@RequestParam(required = false) Long clienteId, @RequestBody List<@NotNull @Valid PreferenciaDTO> novas) {
        configurar.executar(clienteId, novas);
    }

    @GetMapping("/avisos")
    PaginaDTO<AvisoDTO> avisos(@RequestParam(required = false) String cursor,
                               @RequestParam(required = false) Integer limite) {
        return listarAvisos.executar(cursor, limite);
    }
}
