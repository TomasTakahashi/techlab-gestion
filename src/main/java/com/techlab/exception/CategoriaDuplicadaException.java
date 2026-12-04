package com.techlab.exception;

import java.io.Serial;

public class CategoriaDuplicadaException extends ConflictoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public CategoriaDuplicadaException(String nombre) {
        super("La categoría '" + nombre + "' ya existe");
    }
}
