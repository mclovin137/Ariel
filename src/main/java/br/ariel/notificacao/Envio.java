package br.ariel.notificacao;

import java.util.UUID;

record Envio(UUID id, long embarqueId, Canal canal, String destino, String assunto, String corpo, String estado,
             int tentativas) {

    boolean concluido() {
        return "ENVIADO".equals(estado);
    }
}
