package br.ariel.rastreamento.dao;

import br.ariel.rastreamento.dominio.FatoRegistrado;
import br.ariel.rastreamento.dominio.Ocorrencia;
import java.util.List;

public interface IOcorrenciaDAO {

    /** Falso quando o mesmo fato já tinha chegado, por qualquer canal. */
    boolean gravar(long embarqueId, String chaveCte, Ocorrencia o, long recebimentoId);

    /** Os mais recentes, em ordem de acontecimento: passado o limite, quem sai é o fato antigo. */
    List<FatoRegistrado> listar(long embarqueId, int limite);
}
