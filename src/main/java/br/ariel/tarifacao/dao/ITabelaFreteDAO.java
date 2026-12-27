package br.ariel.tarifacao.dao;

import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dominio.Pagina;
import br.ariel.tarifacao.dominio.Rascunho;
import br.ariel.tarifacao.dominio.ResumoDaTabela;
import br.ariel.tarifacao.dominio.Rota;
import br.ariel.tarifacao.dominio.TabelaFrete;
import br.ariel.tarifacao.dominio.TabelaVigente;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ITabelaFreteDAO {

    /** Por transportadora e rota, da versão mais nova para a mais antiga. {@code depoisDe} é o id da última já vista. */
    Pagina<ResumoDaTabela> resumos(Long depoisDe, Limite limite);

    Optional<TabelaFrete> porId(long id);

    List<TabelaVigente> vigentes(Rota rota, LocalDate dia);

    long criar(long transportadoraId, Rota rota, LocalDate inicio, TabelaFrete c);

    Optional<Rascunho> travarRascunho(long id);

    /** Inícios das versões publicadas da mesma rota que ainda valem no início do rascunho ou depois dele. */
    List<LocalDate> publicadasAPartirDe(Rascunho r);

    void encerrarAnterior(Rascunho r);

    void marcarPublicada(long id);
}
