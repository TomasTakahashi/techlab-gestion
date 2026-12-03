package com.techlab.exception;

import java.io.Serial;

public class ProductoRepetidoEnPedidoException extends NegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ProductoRepetidoEnPedidoException(Long productoId) {
        super("El producto con ID " + productoId + " está repetido en el pedido; indicá la cantidad total en un solo ítem");
    }
}
