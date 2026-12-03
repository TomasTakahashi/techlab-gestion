package com.techlab.exception;

import java.io.Serial;

public class StockInsuficienteException extends NegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    public StockInsuficienteException(String producto, int disponible, int pedido) {
        super("Stock insuficiente para '" + producto + "': disponible " + disponible + ", pedido " + pedido);
    }
}
