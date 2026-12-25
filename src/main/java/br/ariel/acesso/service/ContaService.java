package br.ariel.acesso.service;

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

    /** O mesmo endereço, escrito com maiúsculas ou espaços, é a mesma conta. */
    public String normalizar(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
