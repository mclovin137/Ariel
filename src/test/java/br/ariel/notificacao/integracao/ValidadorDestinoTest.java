package br.ariel.notificacao.integracao;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ariel.notificacao.dominio.Canal;
import java.net.InetAddress;
import java.util.List;
import org.junit.jupiter.api.Test;

class ValidadorDestinoTest {

    private final ValidadorDestino validador = new ValidadorDestino(false);

    @Test
    void recusaRedeInternaETruquesDeEndereco() {
        for (String destino : List.of("http://8.8.8.8/x", "https://127.0.0.1/", "https://localhost/", "https://10.0.0.1/",
                "https://169.254.169.254/latest", "https://192.168.0.1/", "https://172.16.0.1/", "https://100.64.0.1/",
                "https://[::1]/", "https://[fd00::1]/", "https://[::ffff:127.0.0.1]/", "https://[64:ff9b::7f00:1]/",
                "https://[2002:7f00:1::]/", "https://0.0.0.0/", "https://8.8.8.8:8443/", "https://a@8.8.8.8/", "file:///etc/passwd", "",
                "https://nao-existe.invalid/")) {
            assertThrows(IllegalArgumentException.class, () -> validador.exigirValido(Canal.WEBHOOK, destino), destino);
        }
        assertDoesNotThrow(() -> validador.exigirValido(Canal.WEBHOOK, "https://8.8.8.8/avisos"));
    }

    @Test
    void reconheceEnderecoPublico() throws Exception {
        assertFalse(ValidadorDestino.interno(InetAddress.getByName("2606:4700::1111")));
        assertFalse(ValidadorDestino.interno(InetAddress.getByName("1.1.1.1")));
        assertTrue(ValidadorDestino.interno(InetAddress.getByName("198.18.0.1")));
    }

    @Test
    void validaEmail() {
        assertDoesNotThrow(() -> validador.exigirValido(Canal.EMAIL, "loja@cliente.com.br"));
        for (String destino : List.of("sem-arroba", "a@b.test\nBcc: c@d.test", "a@b.test,c@d.test", "")) {
            assertThrows(IllegalArgumentException.class, () -> validador.exigirValido(Canal.EMAIL, destino));
        }
        assertThrows(IllegalArgumentException.class, () -> validador.exigirValido(Canal.EMAIL, null));
    }
}
