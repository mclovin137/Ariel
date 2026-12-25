package br.ariel.notificacao;

import br.ariel.rastreamento.dominio.CodigoOcorrencia;

final class Textos {

    private Textos() {
    }

    static String de(CodigoOcorrencia fato) {
        return switch (fato) {
            case COLETADO -> "foi coletado";
            case EM_TRANSITO -> "está em trânsito";
            case ATRASO -> "vai atrasar";
            case AVARIA -> "teve uma avaria registrada";
            case SAIU_PARA_ENTREGA -> "saiu para entrega";
            case ENTREGUE -> "foi entregue";
            case DEVOLVIDO -> "foi devolvido";
        };
    }
}
