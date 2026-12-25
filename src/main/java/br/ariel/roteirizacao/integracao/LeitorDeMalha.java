package br.ariel.roteirizacao.integracao;

import br.ariel.roteirizacao.dominio.Cidade;
import br.ariel.roteirizacao.dominio.Estrada;
import br.ariel.roteirizacao.dominio.Malha;
import br.ariel.roteirizacao.dominio.Roteirizador;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

/** Carrega a malha didática do caderno: distâncias aproximadas, velocidades e pedágios ilustrativos. */
@Configuration
class LeitorDeMalha {

    private static final long METROS_POR_KM = 1_000;
    private static final long SEGUNDOS_POR_HORA = 3_600;

    @Bean
    Malha malha() throws IOException {
        var cidades = linhas("malha/cidades.csv").stream()
                .map(c -> new Cidade(c[0], c[1], Double.parseDouble(c[2]), Double.parseDouble(c[3]))).toList();
        var estradas = linhas("malha/estradas.csv").stream().map(LeitorDeMalha::estrada).toList();
        return new Malha(cidades, estradas);
    }

    @Bean
    Roteirizador roteirizador(Malha malha) {
        return new Roteirizador(malha);
    }

    /** Colunas: origem, destino, km, km/h média e pedágio por eixo em centavos. */
    private static Estrada estrada(String[] c) {
        long km = Long.parseLong(c[2]);
        return new Estrada(c[0], c[1], km * METROS_POR_KM, km * SEGUNDOS_POR_HORA / Long.parseLong(c[3]),
                Long.parseLong(c[4]));
    }

    private static List<String[]> linhas(String arquivo) throws IOException {
        return new ClassPathResource(arquivo).getContentAsString(StandardCharsets.UTF_8).lines()
                .map(l -> l.split(";")).toList();
    }
}
