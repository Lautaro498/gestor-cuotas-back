package org.universidadJPA.exceptions;

/**
 * Excepcion de dominio cuando un registro o entidad referenciada no existe (mapeada a HTTP 404).
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String message) {
        super(message);
    }
}
