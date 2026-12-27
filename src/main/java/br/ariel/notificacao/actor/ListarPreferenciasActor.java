package br.ariel.notificacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.notificacao.builder.AvisoBuilder;
import br.ariel.notificacao.dao.IPreferenciaDAO;
import br.ariel.notificacao.dto.PreferenciaDTO;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ListarPreferenciasActor {

    private final IPreferenciaDAO preferencias;
    private final AvisoBuilder builder;
    private final Identidade identidade;

    ListarPreferenciasActor(IPreferenciaDAO preferencias, AvisoBuilder builder, Identidade identidade) {
        this.preferencias = preferencias;
        this.builder = builder;
        this.identidade = identidade;
    }

    /** {@code clienteInformado} só vale para operador. */
    public List<PreferenciaDTO> executar(Long clienteInformado) {
        return preferencias.listar(identidade.clienteDaOperacao(clienteInformado)).stream().map(builder::resposta).toList();
    }
}
