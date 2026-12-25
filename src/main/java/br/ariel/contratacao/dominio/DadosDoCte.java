package br.ariel.contratacao.dominio;

import br.ariel.acesso.dominio.Cliente;
import br.ariel.tarifacao.dominio.Transportadora;
import java.time.ZonedDateTime;

public record DadosDoCte(Transportadora transportadora, Cliente tomador, Uf origem, Uf destino, long totalCentavos, long pesoKg,
                         long valorNotaCentavos, long numero, ZonedDateTime emissao) {
}
