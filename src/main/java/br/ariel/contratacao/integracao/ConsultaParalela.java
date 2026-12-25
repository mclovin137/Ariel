package br.ariel.contratacao.integracao;

import br.ariel.contratacao.dominio.PedidoDeOferta;
import br.ariel.contratacao.dominio.Proposta;
import br.ariel.contratacao.dominio.ResultadoDaConsulta;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Pergunta a todas as fontes ao mesmo tempo. Quem passa do próprio prazo fica de fora e é informado. */
@Component
public class ConsultaParalela {

    private static final Logger LOG = LoggerFactory.getLogger(ConsultaParalela.class);

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public ResultadoDaConsulta consultar(List<IFonteDeOfertas> fontes, PedidoDeOferta pedido) {
        long inicio = System.nanoTime();
        var respostas = fontes.stream().map(f -> executor.submit(() -> f.consultar(pedido))).toList();
        var propostas = new ArrayList<Proposta>();
        var semResposta = new ArrayList<String>();
        for (int i = 0; i < fontes.size(); i++) {
            var fonte = fontes.get(i);
            var resposta = respostas.get(i);
            try {
                propostas.addAll(resposta.get(restante(fonte.prazo(), inicio), TimeUnit.NANOSECONDS));
            } catch (TimeoutException e) {
                // Sem interromper: cortar uma consulta no meio derruba a conexão do banco. O HTTP tem prazo próprio.
                resposta.cancel(false);
                semResposta.add(fonte.nome());
            } catch (ExecutionException e) {
                LOG.warn("fonte de preço {} falhou: {}", fonte.nome(), e.getCause().toString());
                semResposta.add(fonte.nome());
            } catch (InterruptedException e) {
                respostas.forEach(r -> r.cancel(true));
                Thread.currentThread().interrupt();
                throw new IllegalStateException("cotação interrompida", e);
            }
        }
        return new ResultadoDaConsulta(propostas, semResposta);
    }

    private static long restante(Duration prazo, long inicio) {
        return Math.max(0, prazo.toNanos() - (System.nanoTime() - inicio));
    }
}
