package com.techlab.exception;

import java.io.Serial;

/**
 * Email o contraseña incorrectos. El mensaje no dice cuál de los dos falló, para no revelar
 * qué emails están registrados. La API responde 401 Unauthorized.
 */
public class CredencialesInvalidasException extends NegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    public CredencialesInvalidasException() {
        super("Email o contraseña incorrectos");
    }
}
