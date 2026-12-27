package br.ariel.contratacao.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.CteAutorizado;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

public interface IEmbarqueDAO {

    /** Entregas no prazo por transportadora, em pontos-base. */
    Map<Long, Integer> desempenho();

    long proximoNumeroCte();

    long criar(Cotacao c, Cotacao.Opcao opcao, LocalDate previsao, String justificativa, CteAutorizado cte);

    void vincularNota(long embarqueId, NotaFiscal n);

    Optional<Embarque> buscar(long id);

    Optional<Embarque> porChave(String chaveCte);

    Optional<Embarque> porNota(NotaFiscal n);

    /** Número da nota em qualquer série e emissor; {@code clienteId} nulo procura em todos. */
    Pagina<Embarque> porNumeroDaNota(long numero, Long clienteId, Long depoisDe, Limite limite);

    /** Do mais novo para o mais antigo. {@code clienteId} nulo lista todos; {@code depoisDe} é o id do último já visto. */
    Pagina<Embarque> listar(Long clienteId, Long depoisDe, Limite limite);

    String xml(long embarqueId);

    void registrarDesfecho(long embarqueId, boolean noPrazo);
}
