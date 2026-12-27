package br.ariel.contratacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.contratacao.dao.ICotacaoDAO;
import br.ariel.contratacao.dominio.Cotacao;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Vazio também quando a cotação é de outro cliente: quem pergunta não fica sabendo que ela existe. */
@Component
public class AcharCotacaoActor {

    private final ICotacaoDAO cotacoes;
    private final Identidade identidade;

    AcharCotacaoActor(ICotacaoDAO cotacoes, Identidade identidade) {
        this.cotacoes = cotacoes;
        this.identidade = identidade;
    }

    public Optional<Cotacao> executar(UUID id) {
        return cotacoes.buscar(id).filter(c -> identidade.podeVer(c.clienteId()));
    }
}
