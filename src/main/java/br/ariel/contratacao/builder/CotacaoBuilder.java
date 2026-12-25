package br.ariel.contratacao.builder;

import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.Oferta;
import br.ariel.contratacao.dominio.Proposta;
import br.ariel.contratacao.dominio.Ranking;
import br.ariel.contratacao.dto.CotacaoDTO;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class CotacaoBuilder {

    /** Ordena as propostas; a primeira opção é a recomendada. */
    public List<Cotacao.Opcao> opcoes(List<Proposta> propostas, Map<Long, Integer> desempenho, Ranking.Pesos pesos) {
        var ofertas = propostas.stream().map(p -> new Oferta(p.transportadora().id(), p.totalCentavos(), p.prazoDiasUteis(),
                desempenho.get(p.transportadora().id()))).toList();
        return Ranking.ordenar(ofertas, pesos).stream()
                .map(c -> opcao(propostas.get(ofertas.indexOf(c.oferta())), c)).toList();
    }

    private static Cotacao.Opcao opcao(Proposta p, Ranking.Colocada c) {
        return new Cotacao.Opcao(p.transportadora().id(), p.transportadora().nome(), p.tabelaId(), p.versaoTabela(), p.itens(),
                p.totalCentavos(), p.prazoDiasUteis(), c.oferta().desempenhoBp(), c.nota());
    }

    public CotacaoDTO resposta(Cotacao c) {
        return new CotacaoDTO(c.id(), c.clienteId(), new CotacaoDTO.RotaDTO(c.rota().ufOrigem(), c.rota().ufDestino()),
                new CotacaoDTO.CargaDTO(c.carga().pesoRealKg(), c.carga().cubagemDm3(), c.carga().valorNotaCentavos()),
                c.opcoes().stream().map(CotacaoBuilder::resposta).toList(), c.semResposta(), c.versaoRegra(), c.criadaEm());
    }

    private static CotacaoDTO.OpcaoDTO resposta(Cotacao.Opcao o) {
        return new CotacaoDTO.OpcaoDTO(o.transportadoraId(), o.transportadora(), o.tabelaId(), o.versaoTabela(),
                o.itens().stream().map(i -> new CotacaoDTO.ItemDTO(i.nome(), i.centavos())).toList(), o.totalCentavos(),
                o.prazoDiasUteis(), o.desempenhoBp(), o.nota());
    }
}
