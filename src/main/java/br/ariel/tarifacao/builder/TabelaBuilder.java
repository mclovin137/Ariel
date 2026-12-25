package br.ariel.tarifacao.builder;

import br.ariel.tarifacao.dominio.Condicoes;
import br.ariel.tarifacao.dominio.FaixasPeso;
import br.ariel.tarifacao.dominio.ResumoDaTabela;
import br.ariel.tarifacao.dominio.TabelaFrete;
import br.ariel.tarifacao.dominio.Transportadora;
import br.ariel.tarifacao.dto.NovaTabelaDTO;
import br.ariel.tarifacao.dto.ResumoDaTabelaDTO;
import br.ariel.tarifacao.dto.TransportadoraDTO;
import org.springframework.stereotype.Component;

@Component
public class TabelaBuilder {

    public Condicoes condicoes(NovaTabelaDTO.CondicoesDTO c) {
        return new Condicoes(c.freteMinimoCentavos(), c.adValoremBp(), c.grisBp(), c.pedagio100kgCentavos(), c.tdeCentavos(),
                c.prazoDiasUteis());
    }

    /** Construir a tabela valida valores e faixas, com mensagens claras, antes de qualquer gravação. */
    public TabelaFrete tabela(Condicoes c, FaixasPeso faixas) {
        return new TabelaFrete(0, 1, faixas, c.freteMinimoCentavos(), c.adValoremBp(), c.grisBp(), c.pedagio100kgCentavos(),
                c.tdeCentavos(), c.prazoDiasUteis());
    }

    public TransportadoraDTO resposta(Transportadora t) {
        return new TransportadoraDTO(t.id(), t.cnpj(), t.nome());
    }

    public ResumoDaTabelaDTO resposta(ResumoDaTabela r) {
        return new ResumoDaTabelaDTO(r.id(), r.transportadora(), r.ufOrigem(), r.ufDestino(), r.versao(), r.inicio(), r.fim(),
                r.publicada());
    }
}
