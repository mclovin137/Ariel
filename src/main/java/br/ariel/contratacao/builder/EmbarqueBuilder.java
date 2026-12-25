package br.ariel.contratacao.builder;

import br.ariel.acesso.dominio.Cliente;
import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.DadosDoCte;
import br.ariel.contratacao.dominio.Embarque;
import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.contratacao.dominio.Uf;
import br.ariel.contratacao.dto.EmbarqueDTO;
import br.ariel.contratacao.dto.NovaContratacaoDTO;
import br.ariel.tarifacao.dominio.Transportadora;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EmbarqueBuilder {

    public EmbarqueDTO resposta(Embarque e) {
        return new EmbarqueDTO(e.id(), e.cotacaoId(), e.clienteId(), e.transportadoraId(), e.totalCentavos(), e.previsao(),
                e.justificativa(), e.chaveCte(), e.protocoloCte(), e.criadoEm());
    }

    public List<NotaFiscal> notas(List<NovaContratacaoDTO.NotaDTO> notas) {
        return notas.stream().map(n -> new NotaFiscal(n.cnpjEmissor(), n.serie(), n.numero())).toList();
    }

    public DadosDoCte dadosDoCte(Cotacao cotacao, Cotacao.Opcao opcao, Transportadora transportadora, Cliente tomador,
                                 long numero, ZonedDateTime emissao) {
        return new DadosDoCte(transportadora, tomador, Uf.de(cotacao.rota().ufOrigem()), Uf.de(cotacao.rota().ufDestino()),
                opcao.totalCentavos(), cotacao.carga().pesoTaxadoKg(), cotacao.carga().valorNotaCentavos(), numero, emissao);
    }
}
