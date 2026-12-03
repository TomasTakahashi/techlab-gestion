package com.techlab.exception;

import java.io.Serial;

public class ProductoDuplicadoException extends ConflictoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ProductoDuplicadoException(String nombre) {
        super("El producto '" + nombre + "' ya existe");
    }

}
