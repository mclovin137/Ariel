package br.ariel.rastreamento.actor;

import br.ariel.rastreamento.dao.IRecebimentoDAO;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Grava o que chegou em transação própria: um erro depois disso não apaga o recebimento. */
@Component
public class ReceberActor {

    private final IRecebimentoDAO recebimentos;

    ReceberActor(IRecebimentoDAO recebimentos) {
        this.recebimentos = recebimentos;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public long executar(CanalDeEntrada canal, long transportadoraId, String conteudo) {
        // O PostgreSQL não aceita o caractere nulo em texto.
        return recebimentos.criar(canal, transportadoraId, conteudo.replace('\0', '\uFFFD'));
    }
}
