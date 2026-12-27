package br.ariel.rastreamento.actor;

import br.ariel.comum.dominio.CursorNumerico;
import br.ariel.comum.dominio.Limite;
import br.ariel.contratacao.actor.AcharEmbarqueActor;
import br.ariel.rastreamento.builder.LinhaDoTempoBuilder;
import br.ariel.rastreamento.dao.IOcorrenciaDAO;
import br.ariel.rastreamento.dao.ISituacaoDAO;
import br.ariel.rastreamento.dto.LinhaDoTempoDTO;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Vazio também para embarque de outro cliente. */
@Component
public class ConsultarLinhaDoTempoActor {

    private final AcharEmbarqueActor embarques;
    private final ISituacaoDAO situacoes;
    private final IOcorrenciaDAO ocorrencias;
    private final LinhaDoTempoBuilder builder;

    ConsultarLinhaDoTempoActor(AcharEmbarqueActor embarques, ISituacaoDAO situacoes, IOcorrenciaDAO ocorrencias,
                               LinhaDoTempoBuilder builder) {
        this.embarques = embarques;
        this.situacoes = situacoes;
        this.ocorrencias = ocorrencias;
        this.builder = builder;
    }

    /** Sem {@code limite}, traz o máximo: quase todo embarque cabe inteiro numa página. */
    public Optional<LinhaDoTempoDTO> executar(long embarqueId, String cursor, Integer limite) {
        var antesDe = CursorNumerico.ler(cursor);
        var porPagina = Limite.de(limite == null ? Integer.valueOf(Limite.MAXIMO) : limite);
        return embarques.executar(embarqueId)
                .map(e -> builder.resposta(situacoes.buscar(e.id()), ocorrencias.listar(e.id(), antesDe, porPagina)));
    }
}
