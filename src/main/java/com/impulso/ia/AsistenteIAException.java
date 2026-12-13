package com.impulso.ia;

/** Fallo al hablar con el modelo local; el mensaje está pensado para mostrarse al usuario. */
public class AsistenteIAException extends RuntimeException {
    public AsistenteIAException(String message) {
        super(message);
    }

    public AsistenteIAException(String message, Throwable cause) {
        super(message, cause);
    }
}
