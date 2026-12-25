package br.ariel.tarifacao.service;

import br.ariel.tarifacao.dominio.Rascunho;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PublicacaoService {

    /**
     * Quando já existe preço para hoje, a versão nova só vale a partir de amanhã.
     *
     * @param conflitos inícios das versões publicadas da mesma rota, em ordem
     */
    public void conferir(Rascunho rascunho, List<LocalDate> conflitos, LocalDate hoje) {
        if (conflitos.stream().anyMatch(inicio -> !inicio.isBefore(rascunho.inicio()))) {
            throw new IllegalStateException("já existe versão publicada com início em " + conflitos.getLast()
                    + " ou depois; escolha um início posterior");
        }
        if (!conflitos.isEmpty() && !rascunho.inicio().isAfter(hoje)) {
            throw new IllegalStateException("já existe preço para " + rascunho.inicio()
                    + "; a nova versão só pode valer a partir de amanhã");
        }
    }
}
