package com.impulso.db;

/** Error de acceso a datos o de regla de negocio, con un mensaje apto para mostrar al usuario. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
