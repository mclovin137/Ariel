package br.ariel.notificacao.dominio;

/** O texto que o cliente recebe, já no formato do canal. */
public record Aviso(String assunto, String corpo) {
}
