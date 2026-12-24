package br.ariel.notificacao;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Impede que o endereço de webhook informado pelo cliente alcance a rede interna. É conferido no cadastro e de
 * novo em cada envio, porque o DNS pode mudar.
 */
@Component
class ValidadorDestino {

    private static final Pattern EMAIL = Pattern.compile("[^\\s@,;<>\"]{1,64}@[A-Za-z0-9.-]{1,190}\\.[A-Za-z]{2,}");
    private static final int PORTA_HTTPS = 443;

    private final boolean permitirInterno;

    ValidadorDestino(@Value("${ariel.notificacao.permitir-destino-interno:false}") boolean permitirInterno) {
        this.permitirInterno = permitirInterno;
    }

    void exigirValido(Canal canal, String destino) {
        if (canal == Canal.EMAIL) {
            if (destino == null || !EMAIL.matcher(destino).matches()) {
                throw new IllegalArgumentException("e-mail de destino inválido");
            }
        } else {
            exigirWebhook(destino);
        }
    }

    private void exigirWebhook(String destino) {
        URI uri;
        try {
            uri = URI.create(destino == null ? "" : destino);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("endereço de webhook inválido", e);
        }
        if (uri.getHost() == null || uri.getUserInfo() != null || destino.length() > 500) {
            throw new IllegalArgumentException("endereço de webhook inválido");
        }
        if (permitirInterno) {
            return;
        }
        if (!"https".equals(uri.getScheme()) || uri.getPort() != -1 && uri.getPort() != PORTA_HTTPS) {
            throw new IllegalArgumentException("o webhook precisa usar https na porta 443");
        }
        try {
            for (var endereco : InetAddress.getAllByName(uri.getHost())) {
                if (interno(endereco)) {
                    throw new IllegalArgumentException("o webhook precisa apontar para um endereço público");
                }
            }
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("o endereço do webhook não foi encontrado", e);
        }
    }

    static boolean interno(InetAddress e) {
        byte[] b = e.getAddress();
        int primeiro = b[0] & 0xff;
        int segundo = b[1] & 0xff;
        boolean reservadoV4 = b.length == 4 && (primeiro == 0 || primeiro >= 240
                || primeiro == 100 && segundo >= 64 && segundo < 128        // CGNAT
                || primeiro == 198 && (segundo == 18 || segundo == 19));    // testes de rede
        // IPv6 público é só 2000::/3; dentro dele, 2002::/16 e 2001::/32 embutem endereços IPv4.
        boolean reservadoV6 = e instanceof Inet6Address && ((primeiro & 0xe0) != 0x20
                || primeiro == 0x20 && segundo == 0x02 || primeiro == 0x20 && segundo == 0x01 && b[2] == 0 && b[3] == 0);
        return reservadoV4 || reservadoV6 || e.isAnyLocalAddress() || e.isLoopbackAddress() || e.isLinkLocalAddress()
                || e.isSiteLocalAddress() || e.isMulticastAddress();
    }
}
