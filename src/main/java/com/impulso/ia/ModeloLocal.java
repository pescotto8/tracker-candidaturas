package com.impulso.ia;

/** Modelo de lenguaje local al que se envía un prompt y del que se recibe la respuesta completa. */
public interface ModeloLocal {

    /**
     * @param prompt instrucciones y contexto para el modelo
     * @return texto generado
     * @throws AsistenteIAException si el modelo no está disponible o no responde
     */
    String generar(String prompt);
}
