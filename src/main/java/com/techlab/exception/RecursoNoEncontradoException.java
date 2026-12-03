package com.techlab.exception;

import java.io.Serial;

/**
 * Se pidió un recurso que no existe. La API responde 404 Not Found.
 */
public abstract class RecursoNoEncontradoException extends NegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    protected RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
