package org.universidadJPA.exceptions;

/**
 * Excepcion de negocio ante violacion de reglas de dominio, duplicados,
 * solapamientos, inmutabilidad o restricciones referenciales (mapeada a HTTP 409).
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String message) {
        super(message);
    }

    public ReglaNegocioException(String message, Throwable cause) {
        super(message, cause);
    }
}
