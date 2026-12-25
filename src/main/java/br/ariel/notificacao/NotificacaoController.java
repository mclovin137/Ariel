package br.ariel.notificacao;

import br.ariel.acesso.integracao.Identidade;
import br.ariel.notificacao.dao.EnvioDAO;
import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.Preferencia;
import br.ariel.rastreamento.dominio.CodigoOcorrencia;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class NotificacaoController {

    record Item(@NotNull CodigoOcorrencia fato, @NotNull Canal canal, @NotBlank String destino) {
    }

    record Aviso(long embarqueId, Canal canal, String destino, String assunto, String estado, int tentativas) {
    }

    private static final int LIMITE_AVISOS = 100;

    private final Notificacao notificacao;
    private final EnvioDAO envios;
    private final Identidade identidade;

    NotificacaoController(Notificacao notificacao, EnvioDAO envios, Identidade identidade) {
        this.notificacao = notificacao;
        this.envios = envios;
        this.identidade = identidade;
    }

    @GetMapping("/preferencias")
    List<Preferencia> preferencias(@RequestParam(required = false) Long clienteId) {
        return notificacao.preferencias(identidade.clienteDaOperacao(clienteId));
    }

    @PutMapping("/preferencias")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void configurar(@RequestParam(required = false) Long clienteId, @RequestBody List<@Valid Item> itens) {
        notificacao.configurarPreferencias(identidade.clienteDaOperacao(clienteId),
                itens.stream().map(i -> new Preferencia(i.fato(), i.canal(), i.destino())).toList());
    }

    @GetMapping("/avisos")
    List<Aviso> avisos() {
        return envios.doCliente(identidade.atual().clienteId(), LIMITE_AVISOS).stream()
                .map(e -> new Aviso(e.embarqueId(), e.canal(), e.destino(), e.assunto(), e.estado(), e.tentativas())).toList();
    }
}
