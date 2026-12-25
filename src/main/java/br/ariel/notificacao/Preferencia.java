package br.ariel.notificacao;

import br.ariel.rastreamento.dominio.CodigoOcorrencia;

public record Preferencia(CodigoOcorrencia fato, Canal canal, String destino) {
}
