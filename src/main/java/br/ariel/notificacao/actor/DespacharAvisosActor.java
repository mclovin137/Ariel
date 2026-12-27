package br.ariel.notificacao.actor;

import br.ariel.notificacao.dao.IEnvioDAO;
import br.ariel.notificacao.integracao.IFila;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Passa os avisos vencidos da tabela para a fila. */
@Component
public class DespacharAvisosActor {

    private static final Logger LOG = LoggerFactory.getLogger(DespacharAvisosActor.class);
    private static final int LOTE = 100;
    private static final Duration PRAZO_NA_FILA = Duration.ofMinutes(5);
    private static final Duration ESPERA_SEM_FILA = Duration.ofSeconds(5);

    private final IEnvioDAO envios;
    private final IFila fila;
    private final TransactionTemplate transacao;

    DespacharAvisosActor(IEnvioDAO envios, IFila fila, TransactionTemplate transacao) {
        this.envios = envios;
        this.fila = fila;
        this.transacao = transacao;
    }

    /** Marca antes de publicar: se o processo cair no meio, o prazo vence e o aviso volta a sair. */
    public void executar() {
        var lote = transacao.execute(t -> {
            var separados = envios.separar(LOTE);
            separados.forEach(e -> envios.marcarNaFila(e.id(), PRAZO_NA_FILA));
            return separados;
        });
        for (var envio : lote) {
            try {
                fila.publicar(envio.id());
            } catch (IllegalStateException e) {
                LOG.warn("fila indisponível; {} aviso(s) esperam no banco", lote.size());
                lote.subList(lote.indexOf(envio), lote.size()).forEach(r -> envios.marcarNaFila(r.id(), ESPERA_SEM_FILA));
                return;
            }
        }
    }
}
