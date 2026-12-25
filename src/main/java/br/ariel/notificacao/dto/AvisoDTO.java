package br.ariel.notificacao.dto;

import br.ariel.notificacao.dominio.Canal;

public record AvisoDTO(long embarqueId, Canal canal, String destino, String assunto, String estado, int tentativas) {
}
