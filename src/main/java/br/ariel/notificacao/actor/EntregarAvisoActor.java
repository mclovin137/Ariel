package br.ariel.notificacao.actor;

import br.ariel.notificacao.dao.IEnvioDAO;
import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.Envio;
import br.ariel.notificacao.integracao.ICarteiro;
import br.ariel.notificacao.integracao.ValidadorDestino;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Entrega um aviso. Pode repetir em caso de queda no meio; o webhook leva o id do envio para o cliente descartar. */
@Component
public class EntregarAvisoActor {

    private static final Logger LOG = LoggerFactory.getLogger(EntregarAvisoActor.class);

    private final IEnvioDAO envios;
    private final ValidadorDestino destinos;
    private final Map<Canal, ICarteiro> carteiros;

    EntregarAvisoActor(IEnvioDAO envios, ValidadorDestino destinos, List<ICarteiro> carteiros) {
        this.envios = envios;
        this.destinos = destinos;
        this.carteiros = carteiros.stream().collect(Collectors.toMap(ICarteiro::canal, Function.identity()));
    }

    public void executar(UUID id) {
        envios.buscar(id).filter(e -> !e.concluido()).ifPresent(this::entregar);
    }

    /** Só o nome da classe: a mensagem do servidor de e-mail pode trazer o endereço do cliente. */
    private static String causa(Exception e) {
        Throwable origem = e;
        while (origem.getCause() != null) {
            origem = origem.getCause();
        }
        return origem.getClass().getSimpleName();
    }

    private void entregar(Envio envio) {
        try {
            destinos.exigirValido(envio.canal(), envio.destino());
            carteiros.get(envio.canal()).entregar(envio);
            envios.marcarEnviado(envio.id());
        } catch (IOException | IllegalArgumentException e) {
            LOG.warn("aviso {} falhou na tentativa {}: {}", envio.id(), envio.tentativas() + 1, causa(e));
            envios.registrarFalha(envio.id());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();   // continua na fila e sai de novo depois
        }
    }
}
