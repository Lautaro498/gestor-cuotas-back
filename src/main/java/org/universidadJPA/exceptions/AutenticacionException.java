package org.universidadJPA.exceptions;

/**
 * Excepcion lanzada cuando fallan las credenciales o la cuenta esta inactiva (mapeada a HTTP 401).
 */
public class AutenticacionException extends RuntimeException {

    public AutenticacionException(String message) {
        super(message);
    }
}
