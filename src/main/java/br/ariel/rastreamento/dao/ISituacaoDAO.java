package br.ariel.rastreamento.dao;

import br.ariel.rastreamento.dominio.SituacaoEmbarque;

public interface ISituacaoDAO {

    void iniciar(long embarqueId);

    /** A trava põe em fila as ocorrências simultâneas do mesmo embarque. */
    SituacaoEmbarque travar(long embarqueId);

    SituacaoEmbarque buscar(long embarqueId);

    void atualizar(long embarqueId, SituacaoEmbarque s);
}
