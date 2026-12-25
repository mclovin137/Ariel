package br.ariel.rastreamento.actor;

import br.ariel.rastreamento.builder.MensagemBuilder;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.Ocorrencia;
import br.ariel.rastreamento.dominio.Resultado;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Guarda a mensagem antes de lê-la: nem a mal formada se perde. */
@Component
public class ReceberWebhookActor {

    private final ReceberActor receber;
    private final MensagemBuilder builder;
    private final RegistrarOcorrenciaActor registrar;
    private final ConcluirRecebimentoActor concluir;

    ReceberWebhookActor(ReceberActor receber, MensagemBuilder builder, RegistrarOcorrenciaActor registrar,
                        ConcluirRecebimentoActor concluir) {
        this.receber = receber;
        this.builder = builder;
        this.registrar = registrar;
        this.concluir = concluir;
    }

    /** Vazio quando a mensagem está fora do formato. */
    public Optional<Resultado> executar(long transportadoraId, byte[] corpo) {
        long recebimento = receber.executar(CanalDeEntrada.WEBHOOK, transportadoraId,
                new String(corpo, StandardCharsets.UTF_8));
        var mensagem = builder.ler(corpo);
        if (mensagem.isEmpty()) {
            concluir.executar(recebimento, Resultado.REVISAO, "mensagem fora do formato");
        }
        return mensagem.map(m -> registrar.porChave(recebimento, transportadoraId, m.chaveCte(),
                new Ocorrencia(m.codigo(), m.dataHora(), m.descricao())));
    }
}
