package br.ariel.notificacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.comum.builder.PaginaBuilder;
import br.ariel.comum.dominio.Limite;
import br.ariel.comum.dto.PaginaDTO;
import br.ariel.notificacao.builder.AvisoBuilder;
import br.ariel.notificacao.dao.IEnvioDAO;
import br.ariel.notificacao.dominio.PosicaoDoEnvio;
import br.ariel.notificacao.dto.AvisoDTO;
import org.springframework.stereotype.Component;

/** O cliente vê os dele; o operador, todos. */
@Component
public class ListarAvisosActor {

    private final IEnvioDAO envios;
    private final AvisoBuilder builder;
    private final Identidade identidade;

    ListarAvisosActor(IEnvioDAO envios, AvisoBuilder builder, Identidade identidade) {
        this.envios = envios;
        this.builder = builder;
        this.identidade = identidade;
    }

    public PaginaDTO<AvisoDTO> executar(String cursor, Integer limite) {
        return PaginaBuilder.resposta(envios.listar(identidade.atual().clienteId(), PosicaoDoEnvio.ler(cursor),
                Limite.de(limite)), builder::resposta);
    }
}
