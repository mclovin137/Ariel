package br.ariel.roteirizacao.rest;

import br.ariel.roteirizacao.actor.BuscarRotaActor;
import br.ariel.roteirizacao.actor.BuscarTrajetoActor;
import br.ariel.roteirizacao.actor.CompararAlgoritmosActor;
import br.ariel.roteirizacao.actor.ListarCidadesActor;
import br.ariel.roteirizacao.dominio.Criterio;
import br.ariel.roteirizacao.dto.CidadeDTO;
import br.ariel.roteirizacao.dto.ComparacaoDTO;
import br.ariel.roteirizacao.dto.TrajetoDTO;
import br.ariel.roteirizacao.dto.TrechoDTO;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rotas")
class RotasREST {

    private final ListarCidadesActor listarCidades;
    private final BuscarRotaActor buscarRota;
    private final CompararAlgoritmosActor comparar;
    private final BuscarTrajetoActor buscarTrajeto;

    RotasREST(ListarCidadesActor listarCidades, BuscarRotaActor buscarRota, CompararAlgoritmosActor comparar,
              BuscarTrajetoActor buscarTrajeto) {
        this.listarCidades = listarCidades;
        this.buscarRota = buscarRota;
        this.comparar = comparar;
        this.buscarTrajeto = buscarTrajeto;
    }

    @GetMapping("/cidades")
    List<CidadeDTO> cidades() {
        return listarCidades.executar();
    }

    @GetMapping
    ResponseEntity<TrechoDTO> rota(@RequestParam String de, @RequestParam String para, @RequestParam Criterio criterio) {
        return ResponseEntity.of(buscarRota.executar(de, para, criterio));
    }

    @GetMapping("/comparacao")
    List<ComparacaoDTO> comparar(@RequestParam String de, @RequestParam String para, @RequestParam Criterio criterio) {
        return comparar.executar(de, para, criterio);
    }

    @GetMapping("/mapa")
    ResponseEntity<TrajetoDTO> mapa(@RequestParam String de, @RequestParam String para) {
        return ResponseEntity.of(buscarTrajeto.executar(de, para));
    }
}
