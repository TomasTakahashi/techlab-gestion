package com.techlab.exception;

import java.io.Serial;

/**
 * La operación choca con el estado actual de los datos (por ejemplo, un nombre repetido).
 * La API responde 409 Conflict.
 */
public abstract class ConflictoException extends NegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    protected ConflictoException(String mensaje) {
        super(mensaje);
    }
}
