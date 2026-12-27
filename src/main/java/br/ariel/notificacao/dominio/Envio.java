package br.ariel.notificacao.dominio;

import java.time.Instant;
import java.util.UUID;

public record Envio(UUID id, long embarqueId, Canal canal, String destino, String assunto, String corpo, String estado,
             int tentativas, Instant atualizadoEm) {

    public PosicaoDoEnvio posicao() {
        return new PosicaoDoEnvio(atualizadoEm, id);
    }

    public boolean concluido() {
        return "ENVIADO".equals(estado);
    }
}
