package br.ariel.roteirizacao.integracao;

import br.ariel.roteirizacao.dominio.Cidade;
import br.ariel.roteirizacao.dominio.Trajeto;
import java.util.Optional;

/** Trajeto em estrada real. Só existe quando há um mapa instalado. */
public interface IMapaReal {

    /** Vazio quando o mapa não cobre os pontos ou não há caminho. */
    Optional<Trajeto> entre(Cidade origem, Cidade destino);
}
