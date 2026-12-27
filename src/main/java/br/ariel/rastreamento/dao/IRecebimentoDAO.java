package br.ariel.rastreamento.dao;

import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.RecebimentoEmRevisao;
import br.ariel.rastreamento.dominio.Resultado;
import java.util.List;

/** Tudo o que chegou das transportadoras, como chegou. */
public interface IRecebimentoDAO {

    long criar(CanalDeEntrada canal, long transportadoraId, String conteudo);

    void concluir(long id, Resultado resultado, String motivo);

    List<RecebimentoEmRevisao> emRevisao(int limite);
}
