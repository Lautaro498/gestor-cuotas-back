package org.universidadJPA.exceptions;

/**
 * Excepcion tecnica de infraestructura o persistencia (mapeada a HTTP 500).
 * Siempre preserva la causa original para el registro completo en los logs.
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
