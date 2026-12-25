package br.ariel.rastreamento.actor;

import br.ariel.contratacao.dominio.NotaFiscal;
import br.ariel.rastreamento.builder.OcorenBuilder;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.Resultado;
import br.ariel.rastreamento.dto.ImportacaoDTO;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Cada nota do arquivo tem a própria transação: uma linha ruim não desfaz as outras. */
@Component
public class ImportarOcorenActor {

    private static final int ERROS_NO_MOTIVO = 20;

    private final ReceberActor receber;
    private final RegistrarOcorrenciaActor registrar;
    private final ConcluirRecebimentoActor concluir;

    ImportarOcorenActor(ReceberActor receber, RegistrarOcorrenciaActor registrar, ConcluirRecebimentoActor concluir) {
        this.receber = receber;
        this.registrar = registrar;
        this.concluir = concluir;
    }

    public ImportacaoDTO executar(long transportadoraId, byte[] arquivo) {
        String texto = new String(arquivo, StandardCharsets.UTF_8);
        long recebimento = receber.executar(CanalDeEntrada.OCOREN, transportadoraId, texto);
        var lido = OcorenBuilder.ler(texto);
        var erros = new ArrayList<>(lido.erros());
        var contagem = new EnumMap<Resultado, Integer>(Resultado.class);
        for (var r : lido.registros()) {
            var resultado = registrar(recebimento, transportadoraId, r, erros);
            resultado.ifPresent(v -> contagem.merge(v, 1, Integer::sum));
        }
        if (!erros.isEmpty()) {
            concluir.executar(recebimento, Resultado.REVISAO,
                    String.join("; ", erros.subList(0, Math.min(ERROS_NO_MOTIVO, erros.size()))));
        }
        return new ImportacaoDTO(contagem.getOrDefault(Resultado.ACEITO, 0), contagem.getOrDefault(Resultado.REPETIDO, 0),
                contagem.getOrDefault(Resultado.REVISAO, 0), erros);
    }

    private Optional<Resultado> registrar(long recebimento, long transportadoraId, OcorenBuilder.Registro r,
                                          List<String> erros) {
        NotaFiscal nota;
        try {
            nota = new NotaFiscal(r.cnpjEmissor(), Integer.parseInt(r.serieNota()), Long.parseLong(r.numeroNota()));
        } catch (IllegalArgumentException e) {
            erros.add("nota " + r.numeroNota() + ": série ou número inválido");
            return Optional.empty();
        }
        var resultado = registrar.porNota(recebimento, transportadoraId, nota, r.ocorrencia());
        if (resultado == Resultado.REVISAO) {
            erros.add("nota " + r.numeroNota() + ": não encontrada ou com código desconhecido");
        }
        return Optional.of(resultado);
    }
}
