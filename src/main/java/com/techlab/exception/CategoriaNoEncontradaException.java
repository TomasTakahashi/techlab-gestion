package com.techlab.exception;

import java.io.Serial;

public class CategoriaNoEncontradaException extends RecursoNoEncontradoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public CategoriaNoEncontradaException(Long id) {
        super("Categoría con ID " + id + " no encontrada");
    }
}
