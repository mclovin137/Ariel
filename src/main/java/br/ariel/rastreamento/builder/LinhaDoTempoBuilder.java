package br.ariel.rastreamento.builder;

import br.ariel.rastreamento.dominio.FatoRegistrado;
import br.ariel.rastreamento.dominio.RecebimentoEmRevisao;
import br.ariel.rastreamento.dominio.SituacaoEmbarque;
import br.ariel.rastreamento.dto.EmRevisaoDTO;
import br.ariel.rastreamento.dto.LinhaDoTempoDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class LinhaDoTempoBuilder {

    public LinhaDoTempoDTO resposta(SituacaoEmbarque s, List<FatoRegistrado> fatos) {
        return new LinhaDoTempoDTO(new LinhaDoTempoDTO.SituacaoDTO(s.estado(), s.atraso(), s.avaria(), s.emRevisao()),
                fatos.stream().map(f -> new LinhaDoTempoDTO.OcorrenciaDTO(f.codigo(), f.fato(), f.em(), f.descricao(),
                        f.canal(), f.foraDeOrdem())).toList());
    }

    public EmRevisaoDTO resposta(RecebimentoEmRevisao r) {
        return new EmRevisaoDTO(r.id(), r.canal(), r.transportadoraId(), r.motivo(), r.conteudo());
    }
}
