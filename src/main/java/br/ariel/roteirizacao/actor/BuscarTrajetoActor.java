package br.ariel.roteirizacao.actor;

import br.ariel.roteirizacao.builder.RotaBuilder;
import br.ariel.roteirizacao.dominio.Malha;
import br.ariel.roteirizacao.dto.TrajetoDTO;
import br.ariel.roteirizacao.integracao.IMapaReal;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Vazio quando o mapa real não está instalado ou não cobre o trajeto. */
@Component
public class BuscarTrajetoActor {

    private final Malha malha;
    private final ObjectProvider<IMapaReal> mapa;
    private final RotaBuilder builder;

    BuscarTrajetoActor(Malha malha, ObjectProvider<IMapaReal> mapa, RotaBuilder builder) {
        this.malha = malha;
        this.mapa = mapa;
        this.builder = builder;
    }

    public Optional<TrajetoDTO> executar(String de, String para) {
        return Optional.ofNullable(mapa.getIfAvailable()).flatMap(m -> m.entre(malha.cidade(de), malha.cidade(para)))
                .map(builder::resposta);
    }
}
