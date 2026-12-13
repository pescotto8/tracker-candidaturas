package com.impulso.ia;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prueba el cliente contra un servidor HTTP falso que imita a Ollama. */
class OllamaModeloTest {

    private HttpServer servidor;

    @AfterEach
    void parar() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    private String arrancar(int estadoGenerate, String cuerpoGenerate) throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/api/tags", ex -> responder(ex, 200, "{\"models\":[]}"));
        servidor.createContext("/api/generate", ex -> responder(ex, estadoGenerate, cuerpoGenerate));
        servidor.start();
        return "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    private static void responder(com.sun.net.httpserver.HttpExchange ex, int estado, String cuerpo) throws IOException {
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(estado, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    @Test
    void returnsTheGeneratedText() throws IOException {
        String host = arrancar(200, "{\"model\":\"llama3.2\",\"response\":\"  Hola mundo  \",\"done\":true}");

        assertEquals("Hola mundo", new OllamaModelo(host, "llama3.2", 10).generar("saluda"));
    }

    @Test
    void emptyResponseIsReportedClearly() throws IOException {
        String host = arrancar(200, "{\"model\":\"llama3.2\",\"response\":\"\",\"done\":true}");

        AsistenteIAException error = assertThrows(AsistenteIAException.class,
                () -> new OllamaModelo(host, "llama3.2", 10).generar("saluda"));

        assertTrue(error.getMessage().contains("respuesta vacía"));
    }

    @Test
    void missingModelTellsHowToInstallIt() throws IOException {
        String host = arrancar(404, "{\"error\":\"model 'llama3.2' not found\"}");

        AsistenteIAException error = assertThrows(AsistenteIAException.class,
                () -> new OllamaModelo(host, "llama3.2", 10).generar("saluda"));

        assertTrue(error.getMessage().contains("ollama pull llama3.2"));
    }

    @Test
    void unreachableServerExplainsHowToStartOllama() {
        AsistenteIAException error = assertThrows(AsistenteIAException.class,
                () -> new OllamaModelo("http://127.0.0.1:1", "llama3.2", 5).generar("saluda"));

        assertTrue(error.getMessage().contains("ollama serve"));
    }
}
