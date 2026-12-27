package br.ariel.rastreamento.rest;

import br.ariel.rastreamento.actor.AutenticarWebhookActor;
import br.ariel.rastreamento.actor.ReceberWebhookActor;
import br.ariel.rastreamento.dominio.Resultado;
import br.ariel.rastreamento.dto.MensagemDTO;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WebhookREST {

    private static final int MAX_BYTES = 16_384;

    private final AutenticarWebhookActor autenticar;
    private final ReceberWebhookActor receber;

    WebhookREST(AutenticarWebhookActor autenticar, ReceberWebhookActor receber) {
        this.autenticar = autenticar;
        this.receber = receber;
    }

    /** 202 para novidade ou item em revisão, 200 para repetição, 401 para assinatura errada. */
    @RequestBody(required = true, content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
            schema = @Schema(implementation = MensagemDTO.class)))
    @ApiResponse(responseCode = "200", description = "Repetida, sem efeito")
    @ApiResponse(responseCode = "202", description = "Recebida; se não puder ser aplicada, fica em revisão")
    @ApiResponse(responseCode = "400", description = "Fora do formato, mas guardada para revisão")
    @ApiResponse(responseCode = "401", description = "Assinatura errada; nada é guardado")
    @ApiResponse(responseCode = "413", description = "Corpo grande demais; nada é guardado")
    @PostMapping("/api/v1/webhooks/ocorrencias/{transportadoraId}")
    ResponseEntity<Void> receber(@PathVariable long transportadoraId,
                                 @RequestHeader(name = "X-Assinatura", required = false) String assinatura,
                                 InputStream entrada) throws IOException {
        byte[] corpo = entrada.readNBytes(MAX_BYTES + 1);
        if (corpo.length > MAX_BYTES) {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).build();
        }
        if (!autenticar.executar(transportadoraId, corpo, assinatura)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        var resultado = receber.executar(transportadoraId, corpo);
        if (resultado.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return resultado.get() == Resultado.REPETIDO ? ResponseEntity.ok().build() : ResponseEntity.accepted().build();
    }
}
