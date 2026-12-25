package br.ariel.acesso.service;

import br.ariel.acesso.dominio.Papel;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ContaService {

    private static final int SENHA_MINIMA = 12;

    public void conferirSenha(String senha) {
        if (senha.length() < SENHA_MINIMA) {
            throw new IllegalArgumentException("a senha precisa de ao menos " + SENHA_MINIMA + " caracteres");
        }
    }

    public void conferirVinculo(Papel papel, Long clienteId) {
        if ((papel == Papel.CLIENTE) != (clienteId != null)) {
            throw new IllegalArgumentException("usuário cliente precisa de um cliente; operador não tem cliente");
        }
    }

    /** O mesmo endereço, escrito com maiúsculas ou espaços, é a mesma conta. */
    public String normalizar(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
