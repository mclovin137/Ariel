package br.ariel.roteirizacao.actor;

import br.ariel.roteirizacao.builder.RotaBuilder;
import br.ariel.roteirizacao.dominio.Malha;
import br.ariel.roteirizacao.dto.CidadeDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ListarCidadesActor {

    private final Malha malha;
    private final RotaBuilder builder;

    ListarCidadesActor(Malha malha, RotaBuilder builder) {
        this.malha = malha;
        this.builder = builder;
    }

    public List<CidadeDTO> executar() {
        return malha.cidades().stream().map(builder::resposta).toList();
    }
}
