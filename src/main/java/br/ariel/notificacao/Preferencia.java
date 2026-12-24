package br.ariel.notificacao;

import br.ariel.rastreamento.CodigoOcorrencia;

public record Preferencia(CodigoOcorrencia fato, Canal canal, String destino) {
}
