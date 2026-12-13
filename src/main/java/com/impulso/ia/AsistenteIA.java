package com.impulso.ia;

import com.impulso.model.Nota;
import com.impulso.model.Oferta;
import com.impulso.util.Config;

import java.util.List;

/** Genera textos de apoyo a una candidatura a partir del contexto de la aplicación. */
public class AsistenteIA {

    private static final int MAX_DESCRIPCION = 1500;

    private final ModeloLocal modelo;

    public AsistenteIA(ModeloLocal modelo) {
        this.modelo = modelo;
    }

    /** Asistente configurado con las claves ollama.host, ollama.model y ollama.timeout. */
    public static AsistenteIA porDefecto() {
        return new AsistenteIA(new OllamaModelo(
                Config.get("ollama.host", "http://localhost:11434"),
                Config.get("ollama.model", "llama3.2"),
                Config.getInt("ollama.timeout", 120)));
    }

    /** Redacta una carta de presentación para la candidatura indicada. */
    public String generarCartaPresentacion(Oferta oferta, List<Nota> notas) {
        return modelo.generar(construirPrompt(oferta, notas));
    }

    static String construirPrompt(Oferta oferta, List<Nota> notas) {
        StringBuilder sb = new StringBuilder();
        sb.append("Eres un asistente que ayuda a un estudiante de Desarrollo de Aplicaciones Multiplataforma ")
          .append("a buscar su primer empleo. Redacta en español una carta de presentación breve (máximo 200 palabras), ")
          .append("profesional y cercana, para esta candidatura. No inventes experiencia ni datos que no aparezcan ")
          .append("en el contexto y termina con «[Tu nombre]» como firma.\n\n");
        sb.append("Puesto: ").append(oferta.getTitulo()).append('\n');
        sb.append("Empresa: ").append(oferta.getEmpresaNombre());
        if (oferta.getEmpresaSector() != null) {
            sb.append(" (sector: ").append(oferta.getEmpresaSector()).append(')');
        }
        sb.append('\n');
        if (oferta.getDescripcion() != null && !oferta.getDescripcion().isBlank()) {
            String d = oferta.getDescripcion().strip();
            sb.append("Descripción de la oferta: ")
              .append(d.length() > MAX_DESCRIPCION ? d.substring(0, MAX_DESCRIPCION) + "…" : d).append('\n');
        }
        if (notas != null && !notas.isEmpty()) {
            sb.append("Notas de seguimiento:\n");
            notas.forEach(n -> sb.append("- ").append(n.getContenido()).append('\n'));
        }
        return sb.toString();
    }
}
