package br.ariel.notificacao.actor;

import br.ariel.notificacao.builder.AvisoBuilder;
import br.ariel.notificacao.dao.IEnvioDAO;
import br.ariel.notificacao.dao.IPreferenciaDAO;
import br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado;
import org.springframework.stereotype.Component;

/** Grava um envio para cada preferência que escolheu o fato. O mesmo evento não gera o mesmo aviso duas vezes. */
@Component
public class AgendarAvisosActor {

    private final IPreferenciaDAO preferencias;
    private final IEnvioDAO envios;
    private final AvisoBuilder builder;

    AgendarAvisosActor(IPreferenciaDAO preferencias, IEnvioDAO envios, AvisoBuilder builder) {
        this.preferencias = preferencias;
        this.envios = envios;
        this.builder = builder;
    }

    public void executar(EmbarqueMudouDeEstado e) {
        preferencias.listar(e.clienteId()).stream().filter(p -> p.fato() == e.fato())
                .forEach(p -> envios.agendar(e, p, builder.aviso(e, p.canal())));
    }
}
