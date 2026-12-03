package com.techlab.dto;

import java.math.BigDecimal;

import com.techlab.model.LineaPedido;

public record LineaPedidoResponse(Long productoId, String producto, int cantidad, BigDecimal precioUnitario,
        BigDecimal subtotal) {

    public static LineaPedidoResponse desde(LineaPedido linea) {
        return new LineaPedidoResponse(linea.getProducto().getId(), linea.getProducto().getNombre(),
                linea.getCantidad(), linea.getPrecioUnitario(), linea.getSubtotal());
    }
}
