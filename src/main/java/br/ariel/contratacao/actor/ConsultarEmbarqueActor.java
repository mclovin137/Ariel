package br.ariel.contratacao.actor;

import br.ariel.contratacao.builder.EmbarqueBuilder;
import br.ariel.contratacao.dto.EmbarqueDTO;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ConsultarEmbarqueActor {

    private final AcharEmbarqueActor achar;
    private final EmbarqueBuilder builder;

    ConsultarEmbarqueActor(AcharEmbarqueActor achar, EmbarqueBuilder builder) {
        this.achar = achar;
        this.builder = builder;
    }

    public Optional<EmbarqueDTO> executar(long id) {
        return achar.executar(id).map(builder::resposta);
    }
}
