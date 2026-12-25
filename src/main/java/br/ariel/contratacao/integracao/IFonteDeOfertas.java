package br.ariel.contratacao.integracao;

import br.ariel.contratacao.dominio.PedidoDeOferta;
import br.ariel.contratacao.dominio.Proposta;
import java.time.Duration;
import java.util.List;

/** De onde vêm preços: as tabelas próprias ou a API de uma transportadora. */
public interface IFonteDeOfertas {

    String nome();

    Duration prazo();

    List<Proposta> consultar(PedidoDeOferta pedido) throws Exception;
}
