package br.ariel.rastreamento.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.RecebimentoEmRevisao;
import br.ariel.rastreamento.dominio.Resultado;

/** Tudo o que chegou das transportadoras, como chegou. */
public interface IRecebimentoDAO {

    long criar(CanalDeEntrada canal, long transportadoraId, String conteudo);

    void concluir(long id, Resultado resultado, String motivo);

    /** Do mais novo para o mais antigo. {@code depoisDe} é o id do último já visto. */
    Pagina<RecebimentoEmRevisao> emRevisao(Long depoisDe, Limite limite);
}
