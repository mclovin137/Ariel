package br.ariel.rastreamento.integracao;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AssinaturaWebhookTest {

    /** Vetor de teste 2 da RFC 4231. */
    private static final byte[] CHAVE = "Jefe".getBytes(UTF_8);
    private static final byte[] CORPO = "what do ya want for nothing?".getBytes(UTF_8);
    private static final String HMAC = "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843";

    @Test
    void confereComOVetorDaRfc() {
        assertTrue(AssinaturaWebhook.confere(CHAVE, CORPO, HMAC));
    }

    @Test
    void recusaCorpoAlteradoEAssinaturaInvalida() {
        assertFalse(AssinaturaWebhook.confere(CHAVE, "outro".getBytes(UTF_8), HMAC));
        assertFalse(AssinaturaWebhook.confere(CHAVE, CORPO, "não é hexadecimal"));
        assertFalse(AssinaturaWebhook.confere(CHAVE, CORPO, ""));
        assertFalse(AssinaturaWebhook.confere(CHAVE, CORPO, null));
    }
}
