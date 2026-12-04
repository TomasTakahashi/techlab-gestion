package com.techlab.exception;

import java.io.Serial;

public class CategoriaConProductosException extends ConflictoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public CategoriaConProductosException(String nombre, long cantidadProductos) {
        super("La categoría '" + nombre + "' no se puede eliminar porque tiene "
                + cantidadProductos + (cantidadProductos == 1 ? " producto" : " productos"));
    }
}
