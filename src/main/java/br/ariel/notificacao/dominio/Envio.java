package br.ariel.notificacao.dominio;

import java.util.UUID;

public record Envio(UUID id, long embarqueId, Canal canal, String destino, String assunto, String corpo, String estado,
             int tentativas) {

    public boolean concluido() {
        return "ENVIADO".equals(estado);
    }
}
