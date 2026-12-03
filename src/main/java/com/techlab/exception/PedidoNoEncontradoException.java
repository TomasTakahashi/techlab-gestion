package com.techlab.exception;

import java.io.Serial;

public class PedidoNoEncontradoException extends RecursoNoEncontradoException {

    @Serial
    private static final long serialVersionUID = 1L;

    public PedidoNoEncontradoException(Long id) {
        super("Pedido con ID " + id + " no encontrado");
    }
}
