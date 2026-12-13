package com.impulso.ia;

import io.github.ollama4j.Ollama;
import io.github.ollama4j.exceptions.OllamaException;
import io.github.ollama4j.models.generate.OllamaGenerateRequest;
import io.github.ollama4j.models.response.OllamaResult;

/** {@link ModeloLocal} respaldado por un servidor Ollama, mediante la librería Ollama4j. */
public class OllamaModelo implements ModeloLocal {

    private final String host;
    private final String modelo;
    private final long timeoutSegundos;

    public OllamaModelo(String host, String modelo, long timeoutSegundos) {
        this.host = host;
        this.modelo = modelo;
        this.timeoutSegundos = timeoutSegundos;
    }

    @Override
    public String generar(String prompt) {
        Ollama ollama = new Ollama(host);
        ollama.setRequestTimeoutSeconds(timeoutSegundos);
        try {
            if (!ollama.ping()) {
                throw sinConexion(null);
            }
            OllamaGenerateRequest peticion = OllamaGenerateRequest.builder()
                    .withModel(modelo)
                    .withPrompt(prompt)
                    .withStreaming(false);
            OllamaResult resultado = ollama.generate(peticion, null);
            String texto = resultado.getResponse();
            if (texto == null || texto.isBlank()) {
                throw new AsistenteIAException("El modelo «" + modelo + "» devolvió una respuesta vacía. Inténtalo de nuevo.");
            }
            return texto.strip();
        } catch (OllamaException e) {
            throw traducir(e);
        }
    }

    private AsistenteIAException traducir(OllamaException e) {
        String detalle = String.valueOf(e.getMessage()).toLowerCase();
        if (detalle.contains("not found") || detalle.contains("404")) {
            return new AsistenteIAException("El modelo «" + modelo + "» no está instalado en Ollama. "
                    + "Descárgalo con: ollama pull " + modelo, e);
        }
        if (detalle.contains("timed out") || detalle.contains("timeout")) {
            return new AsistenteIAException("Ollama tardó más de " + timeoutSegundos
                    + " segundos en responder. Prueba con un modelo más pequeño o aumenta ollama.timeout.", e);
        }
        return sinConexion(e);
    }

    private AsistenteIAException sinConexion(Throwable causa) {
        return new AsistenteIAException("No se pudo conectar con Ollama en " + host + ". "
                + "Comprueba que está en marcha (ollama serve) y que el modelo «" + modelo + "» está instalado.", causa);
    }
}
