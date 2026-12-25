package br.ariel.rastreamento.integracao;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** HMAC-SHA256 em hexadecimal sobre os bytes recebidos, com comparação em tempo constante. */
public final class AssinaturaWebhook {

    private static final String ALGORITMO = "HmacSHA256";

    private AssinaturaWebhook() {
    }

    public static boolean confere(byte[] segredo, byte[] corpo, String assinaturaHex) {
        if (assinaturaHex == null) {
            return false;
        }
        byte[] recebida;
        try {
            recebida = HexFormat.of().parseHex(assinaturaHex);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(calcular(segredo, corpo), recebida);
    }

    public static byte[] calcular(byte[] segredo, byte[] corpo) {
        try {
            var mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(segredo, ALGORITMO));
            return mac.doFinal(corpo);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 indisponível", e);
        }
    }
}
