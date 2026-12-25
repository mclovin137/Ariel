package br.ariel.contratacao.actor;

import br.ariel.contratacao.builder.CotacaoBuilder;
import br.ariel.contratacao.dto.CotacaoDTO;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ConsultarCotacaoActor {

    private final AcharCotacaoActor achar;
    private final CotacaoBuilder builder;

    ConsultarCotacaoActor(AcharCotacaoActor achar, CotacaoBuilder builder) {
        this.achar = achar;
        this.builder = builder;
    }

    public Optional<CotacaoDTO> executar(UUID id) {
        return achar.executar(id).map(builder::resposta);
    }
}
