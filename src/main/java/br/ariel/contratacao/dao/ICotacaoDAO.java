package br.ariel.contratacao.dao;

import br.ariel.contratacao.dominio.Cotacao;
import java.util.Optional;
import java.util.UUID;

public interface ICotacaoDAO {

    void salvar(Cotacao c);

    Optional<Cotacao> buscar(UUID id);
}
