package br.ariel.roteirizacao.builder;

import br.ariel.roteirizacao.dominio.Cidade;
import br.ariel.roteirizacao.dominio.Criterio;
import br.ariel.roteirizacao.dominio.Malha;
import br.ariel.roteirizacao.dominio.Rota;
import br.ariel.roteirizacao.dominio.Trajeto;
import br.ariel.roteirizacao.dto.CidadeDTO;
import br.ariel.roteirizacao.dto.TrajetoDTO;
import br.ariel.roteirizacao.dto.TrechoDTO;
import org.springframework.stereotype.Component;

@Component
public class RotaBuilder {

    public CidadeDTO resposta(Cidade c) {
        return new CidadeDTO(c.sigla(), c.nome(), c.latitude(), c.longitude());
    }

    /** As medidas usam, em cada trecho, a estrada que o critério da busca escolheu. */
    public TrechoDTO resposta(Rota rota, Malha malha, Criterio criterio) {
        return new TrechoDTO(rota.cidades().stream().map(malha::cidade).map(this::resposta).toList(),
                malha.somar(rota.cidades(), Criterio.DISTANCIA, criterio),
                malha.somar(rota.cidades(), Criterio.TEMPO, criterio),
                malha.somar(rota.cidades(), Criterio.PEDAGIO, criterio), rota.expandidas());
    }

    public TrajetoDTO resposta(Trajeto t) {
        return new TrajetoDTO(t.metros(), t.segundos(), t.pontos());
    }
}
