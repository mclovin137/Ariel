package br.ariel.acesso.dao;

import br.ariel.acesso.dominio.Conta;
import br.ariel.acesso.dominio.Papel;
import java.util.Optional;

public interface IContaDAO {

    long criar(String email, String senhaHash, Papel papel, Long clienteId);

    boolean nenhuma();

    Optional<Conta> buscar(String email);
}
