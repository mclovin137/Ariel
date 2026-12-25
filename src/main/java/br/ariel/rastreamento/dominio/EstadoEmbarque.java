package br.ariel.rastreamento.dominio;

/** Estados em ordem de precedência: entre dois fatos, prevalece o de maior posição. */
public enum EstadoEmbarque {
    CRIADO, CTE_AUTORIZADO, COLETADO, EM_TRANSITO, SAIU_PARA_ENTREGA, CANCELADO, DEVOLVIDO, ENTREGUE;

    public boolean encerrado() {
        return compareTo(CANCELADO) >= 0;
    }
}
