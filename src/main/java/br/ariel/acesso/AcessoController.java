package br.ariel.acesso;

import br.ariel.acesso.dominio.Papel;
import br.ariel.acesso.integracao.Identidade;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class AcessoController {

    record Eu(String email, Papel papel, Long clienteId) {
    }

    record NovoCliente(@NotBlank @Pattern(regexp = "[0-9A-Z]{12}[0-9]{2}") String cnpj, @NotBlank String nome) {
    }

    record NovoUsuario(@NotBlank @Email String email, @NotBlank String senha, @NotNull Papel papel, Long clienteId) {
    }

    record Criado(long id) {
    }

    private final Cadastros cadastros;
    private final Identidade identidade;

    AcessoController(Cadastros cadastros, Identidade identidade) {
        this.cadastros = cadastros;
        this.identidade = identidade;
    }

    /** Ler o token faz o Spring gravar o cookie que o front devolve em cada escrita. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf(CsrfToken token) {
        token.getToken();
    }

    @GetMapping("/eu")
    Eu eu() {
        var u = identidade.atual();
        return new Eu(u.getUsername(), u.papel(), u.clienteId());
    }

    @GetMapping("/clientes")
    @PreAuthorize("hasRole('OPERADOR')")
    List<Cadastros.Cliente> clientes() {
        return cadastros.clientes();
    }

    @PostMapping("/clientes")
    @PreAuthorize("hasRole('OPERADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    Criado criarCliente(@Valid @RequestBody NovoCliente novo) {
        return new Criado(cadastros.criarCliente(novo.cnpj(), novo.nome()));
    }

    @PostMapping("/usuarios")
    @PreAuthorize("hasRole('OPERADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    Criado criarUsuario(@Valid @RequestBody NovoUsuario novo) {
        return new Criado(cadastros.criarUsuario(novo.email(), novo.senha(), novo.papel(), novo.clienteId()));
    }
}
