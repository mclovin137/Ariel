package br.ariel.notificacao.actor;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.notificacao.builder.AvisoBuilder;
import br.ariel.notificacao.dao.IPreferenciaDAO;
import br.ariel.notificacao.dto.PreferenciaDTO;
import br.ariel.notificacao.integracao.ValidadorDestino;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ConfigurarPreferenciasActor {

    private static final int MAX_PREFERENCIAS = 20;

    private final IPreferenciaDAO preferencias;
    private final ValidadorDestino destinos;
    private final AvisoBuilder builder;
    private final Identidade identidade;

    ConfigurarPreferenciasActor(IPreferenciaDAO preferencias, ValidadorDestino destinos, AvisoBuilder builder,
                                Identidade identidade) {
        this.preferencias = preferencias;
        this.destinos = destinos;
        this.builder = builder;
        this.identidade = identidade;
    }

    /** {@code clienteInformado} só vale para operador. */
    @Transactional
    public void executar(Long clienteInformado, List<PreferenciaDTO> novas) {
        long clienteId = identidade.clienteDaOperacao(clienteInformado);
        if (novas.size() > MAX_PREFERENCIAS) {
            throw new IllegalArgumentException("no máximo " + MAX_PREFERENCIAS + " preferências");
        }
        novas.forEach(p -> destinos.exigirValido(p.canal(), p.destino()));
        preferencias.substituir(clienteId, novas.stream().map(builder::preferencia).toList());
    }
}
