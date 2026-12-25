package br.ariel.rastreamento;

import br.ariel.contratacao.dominio.ChaveCte;
import br.ariel.rastreamento.dominio.CanalDeEntrada;
import br.ariel.rastreamento.dominio.Ocorrencia;
import br.ariel.rastreamento.dominio.Resultado;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@RestController
@EnableConfigurationProperties(SegredosWebhook.class)
class WebhookController {

    record Mensagem(String chaveCte, Integer codigo, LocalDateTime dataHora, String descricao) {
    }

    private static final int MAX_BYTES = 16_384;
    private static final int MAX_DESCRICAO = 300;

    private final SegredosWebhook segredos;
    private final Rastreamento rastreamento;
    private final JsonMapper json;

    WebhookController(SegredosWebhook segredos, Rastreamento rastreamento, JsonMapper json) {
        this.segredos = segredos;
        this.rastreamento = rastreamento;
        this.json = json;
    }

    /** 202 para novidade ou item em revisão, 200 para repetição, 401 para assinatura errada. */
    @PostMapping("/webhooks/ocorrencias/{transportadoraId}")
    ResponseEntity<Void> receber(@PathVariable long transportadoraId,
                                 @RequestHeader(name = "X-Assinatura", required = false) String assinatura,
                                 InputStream entrada) throws IOException {
        byte[] corpo = entrada.readNBytes(MAX_BYTES + 1);
        if (corpo.length > MAX_BYTES) {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).build();
        }
        if (!segredos.confere(transportadoraId, corpo, assinatura)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        long recebimento = rastreamento.receber(CanalDeEntrada.WEBHOOK, transportadoraId,
                new String(corpo, StandardCharsets.UTF_8));
        var mensagem = ler(corpo);
        if (mensagem == null) {
            rastreamento.mandarParaRevisao(recebimento, "mensagem fora do formato");
            return ResponseEntity.badRequest().build();
        }
        var resultado = rastreamento.registrarPorChave(recebimento, transportadoraId, mensagem.chaveCte(),
                new Ocorrencia(mensagem.codigo(), mensagem.dataHora(), mensagem.descricao()));
        return resultado == Resultado.REPETIDO ? ResponseEntity.ok().build()
                : ResponseEntity.accepted().build();
    }

    private Mensagem ler(byte[] corpo) {
        try {
            var m = json.readValue(corpo, Mensagem.class);
            if (m == null || m.codigo() == null || m.dataHora() == null || m.dataHora().getYear() / 100 != 20) {
                return null;
            }
            new ChaveCte(m.chaveCte());
            String descricao = m.descricao() == null ? "" : m.descricao().replaceAll("\\p{Cntrl}", " ").strip();
            return new Mensagem(m.chaveCte(), m.codigo(), m.dataHora(),
                    descricao.substring(0, Math.min(MAX_DESCRICAO, descricao.length())));
        } catch (JacksonException | IllegalArgumentException e) {
            return null;
        }
    }
}
