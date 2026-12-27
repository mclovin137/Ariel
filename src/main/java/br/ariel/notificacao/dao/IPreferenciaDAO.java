package br.ariel.notificacao.dao;

import br.ariel.notificacao.dominio.Preferencia;
import java.util.List;

public interface IPreferenciaDAO {

    /** Sem limite aqui: a gravação não deixa passar de vinte por cliente. */
    List<Preferencia> listar(long clienteId);

    void substituir(long clienteId, List<Preferencia> novas);
}
