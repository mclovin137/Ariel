package br.ariel.contratacao.service;

import br.ariel.acesso.dominio.Cliente;
import br.ariel.acesso.dominio.Papel;
import br.ariel.contratacao.dominio.Cotacao;
import br.ariel.contratacao.dominio.NotaFiscal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

/** As regras de quem pode contratar o quê. */
@Service
public class ContratacaoService {

    private static final Duration VALIDADE_COTACAO = Duration.ofDays(7);

    public Cotacao.Opcao escolher(Cotacao cotacao, long transportadoraId) {
        return cotacao.opcoes().stream().filter(o -> o.transportadoraId() == transportadoraId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("a transportadora não está nesta cotação"));
    }

    /** Nulo quando nada foi informado, o que só vale para a opção recomendada. */
    public String justificar(Cotacao cotacao, Cotacao.Opcao opcao, String justificativa) {
        String motivo = justificativa == null || justificativa.isBlank() ? null : justificativa.strip();
        if (motivo == null && !opcao.equals(cotacao.opcoes().getFirst())) {
            throw new IllegalArgumentException("escolher outra transportadora exige justificativa");
        }
        return motivo;
    }

    public void conferirValidade(Cotacao cotacao, Instant agora) {
        if (cotacao.criadaEm().isBefore(agora.minus(VALIDADE_COTACAO))) {
            throw new IllegalStateException("esta cotação venceu; cote de novo");
        }
    }

    /** Sem isto, um cliente registraria a nota de outro e receberia as ocorrências dela. */
    public void conferirNotas(List<NotaFiscal> notas, Cliente tomador, Papel quemContrata) {
        if (quemContrata == Papel.CLIENTE && !notas.stream().allMatch(n -> n.cnpjEmissor().equals(tomador.cnpj()))) {
            throw new IllegalArgumentException("a nota fiscal precisa ter sido emitida pelo seu CNPJ");
        }
        if (notas.isEmpty()) {
            throw new IllegalArgumentException("informe ao menos uma nota fiscal");
        }
    }
}
