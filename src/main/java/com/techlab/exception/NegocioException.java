package com.techlab.exception;

import java.io.Serial;

/**
 * Base de las excepciones de reglas de negocio. Las que no son de un tipo más específico
 * (no encontrado o conflicto) se responden como 400 Bad Request.
 */
public abstract class NegocioException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    protected NegocioException(String mensaje) {
        super(mensaje);
    }
}
