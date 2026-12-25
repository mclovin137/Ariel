package br.ariel.rastreamento.dominio;

import java.util.Arrays;
import java.util.Optional;

/** Códigos de ocorrência do projeto (tabela didática do caderno, mais devolução). */
public enum CodigoOcorrencia {
    COLETADO(0, EstadoEmbarque.COLETADO),
    EM_TRANSITO(1, EstadoEmbarque.EM_TRANSITO),
    ATRASO(2, null),
    AVARIA(3, null),
    SAIU_PARA_ENTREGA(4, EstadoEmbarque.SAIU_PARA_ENTREGA),
    ENTREGUE(5, EstadoEmbarque.ENTREGUE),
    DEVOLVIDO(6, EstadoEmbarque.DEVOLVIDO);

    private final int codigo;
    private final EstadoEmbarque estado;

    CodigoOcorrencia(int codigo, EstadoEmbarque estado) {
        this.codigo = codigo;
        this.estado = estado;
    }

    /** Vazio para código desconhecido, que vai para a lista de revisão. */
    public static Optional<CodigoOcorrencia> de(int codigo) {
        return Arrays.stream(values()).filter(c -> c.codigo == codigo).findFirst();
    }

    /** Vazio para atraso e avaria, que marcam o embarque sem mudar o estado. */
    public Optional<EstadoEmbarque> estado() {
        return Optional.ofNullable(estado);
    }
}
