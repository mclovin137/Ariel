package br.ariel.rastreamento.integracao;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Segredo HMAC de cada transportadora, em {@code ariel.webhook.segredos.<id>}. Vem do ambiente. */
@ConfigurationProperties("ariel.webhook")
public class SegredosWebhook {

    private static final int MINIMO_BYTES = 32;

    private final Map<Long, byte[]> segredos = new HashMap<>();

    public SegredosWebhook(Map<Long, String> segredos) {
        if (segredos != null) {
            segredos.forEach((id, texto) -> {
                byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
                if (bytes.length < MINIMO_BYTES) {
                    throw new IllegalArgumentException("o segredo do webhook da transportadora " + id
                            + " precisa de ao menos " + MINIMO_BYTES + " bytes");
                }
                this.segredos.put(id, bytes);
            });
        }
    }

    public boolean confere(long transportadoraId, byte[] corpo, String assinatura) {
        byte[] segredo = segredos.get(transportadoraId);
        return segredo != null && AssinaturaWebhook.confere(segredo, corpo, assinatura);
    }
}
