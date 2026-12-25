package br.ariel.notificacao;

import br.ariel.notificacao.dao.EnvioDAO;
import br.ariel.notificacao.dao.PreferenciaDAO;
import br.ariel.notificacao.dominio.Aviso;
import br.ariel.notificacao.dominio.Preferencia;
import br.ariel.notificacao.integracao.ValidadorDestino;
import br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** API do módulo: preferências do cliente. Reage às mudanças de estado agendando avisos. */
@Service
public class Notificacao {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final int MAX_PREFERENCIAS = 20;

    private final EnvioDAO envios;
    private final PreferenciaDAO preferencias;
    private final ValidadorDestino destinos;
    private final JsonMapper json;

    Notificacao(EnvioDAO envios, PreferenciaDAO preferencias, ValidadorDestino destinos, JsonMapper json) {
        this.envios = envios;
        this.preferencias = preferencias;
        this.destinos = destinos;
        this.json = json;
    }

    public List<Preferencia> preferencias(long clienteId) {
        return preferencias.listar(clienteId);
    }

    @Transactional
    public void configurarPreferencias(long clienteId, List<Preferencia> novas) {
        if (novas.size() > MAX_PREFERENCIAS) {
            throw new IllegalArgumentException("no máximo " + MAX_PREFERENCIAS + " preferências");
        }
        novas.forEach(p -> destinos.exigirValido(p.canal(), p.destino()));
        preferencias.substituir(clienteId, novas);
    }

    @ApplicationModuleListener
    void aoMudar(EmbarqueMudouDeEstado e) {
        var texto = Textos.de(e.fato());
        var corpoJson = new LinkedHashMap<String, Object>();
        corpoJson.put("evento", e.id());
        corpoJson.put("embarque", e.embarqueId());
        corpoJson.put("chaveCte", e.chaveCte());
        corpoJson.put("fato", e.fato());
        corpoJson.put("dataHora", e.em());
        for (var p : preferencias.listar(e.clienteId())) {
            if (p.fato() == e.fato()) {
                envios.agendar(e, p, new Aviso("Embarque " + e.embarqueId() + ": " + texto, switch (p.canal()) {
                    case EMAIL -> "O embarque " + e.embarqueId() + " " + texto + " em " + DATA.format(e.em())
                            + ".\n\nCT-e: " + e.chaveCte() + "\n";
                    case WEBHOOK -> json.writeValueAsString(corpoJson);
                }));
            }
        }
    }
}
