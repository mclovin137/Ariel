package br.ariel.notificacao.integracao;

import br.ariel.notificacao.dominio.Canal;
import br.ariel.notificacao.dominio.Envio;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class CarteiroEmail implements ICarteiro {

    private final JavaMailSender correio;
    private final String remetente;

    CarteiroEmail(JavaMailSender correio, @Value("${ariel.notificacao.remetente:ariel@ariel.test}") String remetente) {
        this.correio = correio;
        this.remetente = remetente;
    }

    @Override
    public Canal canal() {
        return Canal.EMAIL;
    }

    @Override
    public void entregar(Envio envio) throws IOException {
        var mensagem = new SimpleMailMessage();
        mensagem.setFrom(remetente);
        mensagem.setTo(envio.destino());
        mensagem.setSubject(envio.assunto());
        mensagem.setText(envio.corpo());
        try {
            correio.send(mensagem);
        } catch (MailException e) {
            throw new IOException("o servidor de e-mail não aceitou a mensagem", e);
        }
    }
}
