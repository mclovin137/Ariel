package br.ariel.notificacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.notificacao.builder.AvisoBuilder;
import br.ariel.notificacao.dao.IEnvioDAO;
import br.ariel.notificacao.dto.AvisoDTO;
import java.util.List;
import org.springframework.stereotype.Component;

/** O cliente vê os dele; o operador, todos. */
@Component
public class ListarAvisosActor {

    private static final int LIMITE = 100;

    private final IEnvioDAO envios;
    private final AvisoBuilder builder;
    private final Identidade identidade;

    ListarAvisosActor(IEnvioDAO envios, AvisoBuilder builder, Identidade identidade) {
        this.envios = envios;
        this.builder = builder;
        this.identidade = identidade;
    }

    public List<AvisoDTO> executar() {
        return envios.doCliente(identidade.atual().clienteId(), LIMITE).stream().map(builder::resposta).toList();
    }
}
