package br.ariel.rastreamento.actor;

import br.ariel.rastreamento.integracao.SegredosWebhook;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(SegredosWebhook.class)
public class AutenticarWebhookActor {

    private final SegredosWebhook segredos;

    AutenticarWebhookActor(SegredosWebhook segredos) {
        this.segredos = segredos;
    }

    public boolean executar(long transportadoraId, byte[] corpo, String assinatura) {
        return segredos.confere(transportadoraId, corpo, assinatura);
    }
}
