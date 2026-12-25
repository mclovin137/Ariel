package br.ariel.rastreamento.builder;

import br.ariel.contratacao.dominio.ChaveCte;
import br.ariel.rastreamento.dto.MensagemDTO;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class MensagemBuilder {

    private static final int MAX_DESCRICAO = 300;
    private static final int SECULO = 20;

    private final JsonMapper json;

    MensagemBuilder(JsonMapper json) {
        this.json = json;
    }

    /** Vazio quando a mensagem está fora do formato. */
    public Optional<MensagemDTO> ler(byte[] corpo) {
        try {
            return Optional.ofNullable(json.readValue(corpo, MensagemDTO.class)).filter(MensagemBuilder::completa)
                    .map(MensagemBuilder::limpar);
        } catch (JacksonException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static boolean completa(MensagemDTO m) {
        return m.codigo() != null && m.dataHora() != null && m.dataHora().getYear() / 100 == SECULO;
    }

    private static MensagemDTO limpar(MensagemDTO m) {
        String chave = new ChaveCte(m.chaveCte()).valor();
        String descricao = m.descricao() == null ? "" : m.descricao().replaceAll("\\p{Cntrl}", " ").strip();
        return new MensagemDTO(chave, m.codigo(), m.dataHora(),
                descricao.substring(0, Math.min(MAX_DESCRICAO, descricao.length())));
    }
}
