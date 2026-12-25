package br.ariel.notificacao.dominio;

import br.ariel.rastreamento.dominio.CodigoOcorrencia;

public record Preferencia(CodigoOcorrencia fato, Canal canal, String destino) {
}
