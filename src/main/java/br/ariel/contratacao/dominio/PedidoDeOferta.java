package br.ariel.contratacao.dominio;

import br.ariel.tarifacao.dominio.Carga;
import br.ariel.tarifacao.dominio.Rota;
import java.time.LocalDate;

public record PedidoDeOferta(Rota rota, Carga carga, LocalDate dia) {
}
