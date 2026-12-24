package br.ariel.notificacao;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Encaminha uma porta local para um serviço. Desligar derruba as conexões abertas e recusa as novas. */
final class Tomada implements AutoCloseable {

    private final String host;
    private final int porta;
    private final ServerSocket entrada;
    private final Set<Socket> abertas = ConcurrentHashMap.newKeySet();
    private volatile boolean ligada = true;

    Tomada(String host, int porta) {
        this.host = host;
        this.porta = porta;
        try {
            entrada = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Thread.ofVirtual().start(this::aceitar);
    }

    int portaLocal() {
        return entrada.getLocalPort();
    }

    void desligar() {
        ligada = false;
        abertas.forEach(Tomada::fechar);
        abertas.clear();
    }

    void ligar() {
        ligada = true;
    }

    private void aceitar() {
        while (!entrada.isClosed()) {
            try {
                var cliente = entrada.accept();
                if (!ligada) {
                    fechar(cliente);
                    continue;
                }
                var servico = new Socket(host, porta);
                abertas.add(cliente);
                abertas.add(servico);
                copiar(cliente, servico);
                copiar(servico, cliente);
            } catch (IOException e) {
                // porta fechada ou serviço fora do ar: a próxima conexão tenta de novo
            }
        }
    }

    private static void copiar(Socket de, Socket para) {
        Thread.ofVirtual().start(() -> {
            try {
                de.getInputStream().transferTo(para.getOutputStream());
            } catch (IOException e) {
                // conexão derrubada
            } finally {
                fechar(de);
                fechar(para);
            }
        });
    }

    private static void fechar(Socket s) {
        try {
            s.close();
        } catch (IOException e) {
            // já fechada
        }
    }

    @Override
    public void close() throws IOException {
        desligar();
        entrada.close();
    }
}
