package br.ariel.rastreamento.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.rastreamento.dominio.FatoRegistrado;
import br.ariel.rastreamento.dominio.Ocorrencia;

public interface IOcorrenciaDAO {

    /** Falso quando o mesmo fato já tinha chegado, por qualquer canal. */
    boolean gravar(long embarqueId, String chaveCte, Ocorrencia o, long recebimentoId);

    /** Do mais recente para o mais antigo. {@code antesDe} é o id do fato mais antigo já visto. */
    Pagina<FatoRegistrado> listar(long embarqueId, Long antesDe, Limite limite);
}
