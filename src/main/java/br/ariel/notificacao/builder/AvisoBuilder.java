package br.ariel.notificacao.builder;

import br.ariel.notificacao.dominio.Aviso;
import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.Envio;
import br.ariel.notificacao.dominio.Preferencia;
import br.ariel.notificacao.dto.AvisoDTO;
import br.ariel.notificacao.dto.PreferenciaDTO;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import br.ariel.rastreamento.dominio.EmbarqueMudouDeEstado;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class AvisoBuilder {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final JsonMapper json;

    AvisoBuilder(JsonMapper json) {
        this.json = json;
    }

    public Aviso aviso(EmbarqueMudouDeEstado e, Canal canal) {
        String texto = texto(e.fato());
        return new Aviso("Embarque " + e.embarqueId() + ": " + texto, switch (canal) {
            case EMAIL -> "O embarque " + e.embarqueId() + " " + texto + " em " + DATA.format(e.em()) + ".\n\nCT-e: "
                    + e.chaveCte() + "\n";
            case WEBHOOK -> json.writeValueAsString(corpo(e));
        });
    }

    private static Map<String, Object> corpo(EmbarqueMudouDeEstado e) {
        var corpo = new LinkedHashMap<String, Object>();
        corpo.put("evento", e.id());
        corpo.put("embarque", e.embarqueId());
        corpo.put("chaveCte", e.chaveCte());
        corpo.put("fato", e.fato());
        corpo.put("dataHora", e.em());
        return corpo;
    }

    public static String texto(CodigoOcorrencia fato) {
        return switch (fato) {
            case COLETADO -> "foi coletado";
            case EM_TRANSITO -> "está em trânsito";
            case ATRASO -> "vai atrasar";
            case AVARIA -> "teve uma avaria registrada";
            case SAIU_PARA_ENTREGA -> "saiu para entrega";
            case ENTREGUE -> "foi entregue";
            case DEVOLVIDO -> "foi devolvido";
        };
    }

    public AvisoDTO resposta(Envio e) {
        return new AvisoDTO(e.embarqueId(), e.canal(), e.destino(), e.assunto(), e.estado(), e.tentativas());
    }

    public PreferenciaDTO resposta(Preferencia p) {
        return new PreferenciaDTO(p.fato(), p.canal(), p.destino());
    }

    public Preferencia preferencia(PreferenciaDTO p) {
        return new Preferencia(p.fato(), p.canal(), p.destino());
    }
}
