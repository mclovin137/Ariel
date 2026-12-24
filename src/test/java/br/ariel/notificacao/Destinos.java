package br.ariel.notificacao;

import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Servidores SMTP e HTTP mínimos que guardam o que receberam. */
final class Destinos implements AutoCloseable {

    final List<String> emails = new CopyOnWriteArrayList<>();
    final List<String> webhooks = new CopyOnWriteArrayList<>();
    /** Quantas vezes o webhook ainda vai responder 500. */
    final AtomicInteger falhasRestantes = new AtomicInteger();

    private final ServerSocket smtp;
    private final HttpServer http;

    Destinos() {
        try {
            smtp = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
            http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Thread.ofVirtual().start(this::aceitarEmails);
        http.createContext("/", troca -> {
            String corpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            boolean falhar = falhasRestantes.getAndUpdate(n -> Math.max(0, n - 1)) > 0;
            if (!falhar) {
                webhooks.add(corpo);
            }
            troca.sendResponseHeaders(falhar ? 500 : 204, -1);
            troca.close();
        });
        http.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        http.createContext("/goteja", troca -> {
            troca.sendResponseHeaders(200, 0);
            try (var saida = troca.getResponseBody()) {
                for (int i = 0; i < 60; i++) {
                    saida.write('.');
                    saida.flush();
                    Thread.sleep(1_000);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        http.start();
    }

    int portaSmtp() {
        return smtp.getLocalPort();
    }

    String urlWebhook() {
        return "http://127.0.0.1:" + http.getAddress().getPort() + "/avisos";
    }

    private void aceitarEmails() {
        while (!smtp.isClosed()) {
            try {
                var cliente = smtp.accept();
                Thread.ofVirtual().start(() -> conversar(cliente));
            } catch (IOException e) {
                return;
            }
        }
    }

    private void conversar(Socket cliente) {
        try (cliente; var leitor = new BufferedReader(new InputStreamReader(cliente.getInputStream(), StandardCharsets.UTF_8))) {
            responder(cliente, "220 teste");
            for (String linha = leitor.readLine(); linha != null; linha = leitor.readLine()) {
                if (linha.startsWith("DATA")) {
                    responder(cliente, "354 ok");
                    var mensagem = new StringBuilder();
                    for (linha = leitor.readLine(); !".".equals(linha); linha = leitor.readLine()) {
                        mensagem.append(linha).append('\n');
                    }
                    emails.add(mensagem.toString());
                }
                responder(cliente, linha.startsWith("QUIT") ? "221 tchau" : "250 ok");
            }
        } catch (IOException e) {
            // conexão encerrada pelo cliente
        }
    }

    private static void responder(Socket cliente, String linha) throws IOException {
        cliente.getOutputStream().write((linha + "\r\n").getBytes(StandardCharsets.US_ASCII));
    }

    @Override
    public void close() throws IOException {
        smtp.close();
        http.stop(0);
    }
}
