package br.ariel.rastreamento.dominio;

import java.util.Optional;

/**
 * Situação do embarque. Aplicar as mesmas ocorrências em qualquer ordem, com ou sem repetição, dá o mesmo
 * resultado, porque cada campo só cresce.
 */
public record SituacaoEmbarque(EstadoEmbarque estado, boolean atraso, boolean avaria, boolean emRevisao) {

    public static SituacaoEmbarque inicial() {
        return new SituacaoEmbarque(EstadoEmbarque.CRIADO, false, false, false);
    }

    public SituacaoEmbarque aplicar(Ocorrencia ocorrencia) {
        Optional<CodigoOcorrencia> conhecido = CodigoOcorrencia.de(ocorrencia.codigo());
        if (conhecido.isEmpty()) {
            return new SituacaoEmbarque(estado, atraso, avaria, true);
        }
        var codigo = conhecido.get();
        return new SituacaoEmbarque(codigo.estado().map(this::avancar).orElse(estado),
                atraso || codigo == CodigoOcorrencia.ATRASO,
                avaria || codigo == CodigoOcorrencia.AVARIA,
                emRevisao);
    }

    private EstadoEmbarque avancar(EstadoEmbarque novo) {
        return novo.compareTo(estado) > 0 ? novo : estado;
    }
}
