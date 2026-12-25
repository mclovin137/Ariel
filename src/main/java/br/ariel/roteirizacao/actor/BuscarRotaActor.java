package br.ariel.roteirizacao.actor;

import br.ariel.roteirizacao.builder.RotaBuilder;
import br.ariel.roteirizacao.dominio.Criterio;
import br.ariel.roteirizacao.dominio.Malha;
import br.ariel.roteirizacao.dominio.Roteirizador;
import br.ariel.roteirizacao.dto.TrechoDTO;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class BuscarRotaActor {

    private final Malha malha;
    private final Roteirizador roteirizador;
    private final RotaBuilder builder;

    BuscarRotaActor(Malha malha, Roteirizador roteirizador, RotaBuilder builder) {
        this.malha = malha;
        this.roteirizador = roteirizador;
        this.builder = builder;
    }

    public Optional<TrechoDTO> executar(String de, String para, Criterio criterio) {
        return roteirizador.melhorRota(de, para, criterio).map(r -> builder.resposta(r, malha, criterio));
    }
}
