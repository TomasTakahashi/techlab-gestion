package com.techlab.exception;

import java.io.Serial;

public class PedidoYaCanceladoException extends ConflictoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public PedidoYaCanceladoException(Long id) {
        super("El pedido con ID " + id + " ya está cancelado");
    }
}
