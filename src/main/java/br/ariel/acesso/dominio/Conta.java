package br.ariel.acesso.dominio;

/** Usuário como está no banco. {@code clienteId} é nulo para operadores. */
public record Conta(long id, String email, String senhaHash, Papel papel, Long clienteId) {

    @Override
    public String toString() {
        return "Conta[id=" + id + "]";
    }
}
