package com.techlab.exception;

import java.io.Serial;

public class ProductoConPedidosException extends ConflictoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ProductoConPedidosException(String nombre) {
        super("El producto '" + nombre + "' no se puede eliminar porque figura en pedidos");
    }
}
