package br.ariel.notificacao.integracao;

import br.ariel.notificacao.dominio.Canal;
import java.math.BigInteger;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Impede que o endereço de webhook informado pelo cliente alcance a rede interna. É conferido no cadastro e de
 * novo em cada envio, porque o DNS pode mudar.
 */
@Component
public class ValidadorDestino {

    private static final Pattern EMAIL = Pattern.compile("[^\\s@,;<>\"]{1,64}@[A-Za-z0-9.-]{1,190}\\.[A-Za-z]{2,}");
    private static final int PORTA_HTTPS = 443;
    private static final List<Rede> RESERVADAS_V4 = Stream.of("0.0.0.0/8", "10.0.0.0/8", "100.64.0.0/10", "127.0.0.0/8",
            "169.254.0.0/16", "172.16.0.0/12", "192.0.0.0/24", "192.168.0.0/16", "198.18.0.0/15", "224.0.0.0/3")
            .map(Rede::de).toList();
    private static final Rede PUBLICA_V6 = Rede.de("2000::/3");
    private static final List<Rede> RESERVADAS_V6 = Stream.of("2001::/32", "2001:db8::/32", "2002::/16")
            .map(Rede::de).toList();

    private final boolean permitirInterno;

    ValidadorDestino(@Value("${ariel.notificacao.permitir-destino-interno:false}") boolean permitirInterno) {
        this.permitirInterno = permitirInterno;
    }

    public void exigirValido(Canal canal, String destino) {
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

    /** IPv4: fora das redes reservadas. IPv6: só 2000::/3, sem os blocos que embutem IPv4 ou são de documentação. */
    static boolean interno(InetAddress endereco) {
        byte[] bytes = endereco.getAddress();
        if (bytes.length == 4) {
            return RESERVADAS_V4.stream().anyMatch(r -> r.contem(bytes));
        }
        return !PUBLICA_V6.contem(bytes) || RESERVADAS_V6.stream().anyMatch(r -> r.contem(bytes));
    }

    private record Rede(BigInteger base, int bits) {

        static Rede de(String cidr) {
            var partes = cidr.split("/");
            // O texto é sempre um IP literal: não há consulta ao DNS.
            byte[] bytes = literal(partes[0]);
            int bits = bytes.length * 8 - Integer.parseInt(partes[1]);
            return new Rede(new BigInteger(1, bytes).shiftRight(bits), bits);
        }

        private static byte[] literal(String ip) {
            try {
                return InetAddress.getByName(ip).getAddress();
            } catch (UnknownHostException e) {
                throw new IllegalArgumentException(ip, e);
            }
        }

        boolean contem(byte[] endereco) {
            return new BigInteger(1, endereco).shiftRight(bits).equals(base);
        }
    }
}
