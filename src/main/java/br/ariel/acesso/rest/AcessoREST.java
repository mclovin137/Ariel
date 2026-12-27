package br.ariel.acesso.rest;

import br.ariel.acesso.actor.ConsultarEuActor;
import br.ariel.acesso.actor.CriarClienteActor;
import br.ariel.acesso.actor.CriarUsuarioActor;
import br.ariel.acesso.actor.ListarClientesActor;
import br.ariel.acesso.dto.ClienteDTO;
import br.ariel.acesso.dto.CriadoDTO;
import br.ariel.acesso.dto.EuDTO;
import br.ariel.acesso.dto.NovoClienteDTO;
import br.ariel.acesso.dto.NovoUsuarioDTO;
import br.ariel.comum.dto.PaginaDTO;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
class AcessoREST {

    private final ConsultarEuActor consultarEu;
    private final ListarClientesActor listarClientes;
    private final CriarClienteActor criarCliente;
    private final CriarUsuarioActor criarUsuario;

    AcessoREST(ConsultarEuActor consultarEu, ListarClientesActor listarClientes, CriarClienteActor criarCliente,
               CriarUsuarioActor criarUsuario) {
        this.consultarEu = consultarEu;
        this.listarClientes = listarClientes;
        this.criarCliente = criarCliente;
        this.criarUsuario = criarUsuario;
    }

    /** Ler o token faz o Spring gravar o cookie que o front devolve em cada escrita. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf(@Parameter(hidden = true) CsrfToken token) {
        token.getToken();
    }

    @GetMapping("/eu")
    EuDTO eu() {
        return consultarEu.executar();
    }

    @GetMapping("/clientes")
    @PreAuthorize("hasRole('OPERADOR')")
    PaginaDTO<ClienteDTO> clientes(@RequestParam(required = false) String cursor, @RequestParam(required = false) Integer limite) {
        return listarClientes.executar(cursor, limite);
    }

    @PostMapping("/clientes")
    @PreAuthorize("hasRole('OPERADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    CriadoDTO criarCliente(@Valid @RequestBody NovoClienteDTO novo) {
        return new CriadoDTO(criarCliente.executar(novo.cnpj(), novo.nome()));
    }

    @PostMapping("/usuarios")
    @PreAuthorize("hasRole('OPERADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    CriadoDTO criarUsuario(@Valid @RequestBody NovoUsuarioDTO novo) {
        return new CriadoDTO(criarUsuario.executar(novo.email(), novo.senha(), novo.papel(), novo.clienteId()));
    }
}
