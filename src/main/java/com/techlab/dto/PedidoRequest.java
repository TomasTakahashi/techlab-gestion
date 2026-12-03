package com.techlab.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

/**
 * Datos que el cliente envía para crear un pedido: qué productos y cuántas unidades de cada uno.
 */
public record PedidoRequest(

        @NotEmpty(message = "El pedido debe tener al menos un producto")
        List<@Valid ItemPedidoRequest> items) {
}
