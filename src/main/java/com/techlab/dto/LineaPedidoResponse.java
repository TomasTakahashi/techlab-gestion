package com.techlab.dto;

import java.math.BigDecimal;

import com.techlab.model.LineaPedido;

import io.swagger.v3.oas.annotations.media.Schema;

public record LineaPedidoResponse(
        @Schema(example = "1") Long productoId,
        @Schema(description = "Nombre del producto", example = "Mouse inalámbrico") String producto,
        @Schema(example = "2") int cantidad,
        @Schema(description = "Precio al momento de la compra", example = "15000.50") BigDecimal precioUnitario,
        @Schema(description = "Precio unitario × cantidad", example = "30001.00") BigDecimal subtotal) {

    public static LineaPedidoResponse desde(LineaPedido linea) {
        return new LineaPedidoResponse(linea.getProducto().getId(), linea.getProducto().getNombre(),
                linea.getCantidad(), linea.getPrecioUnitario(), linea.getSubtotal());
    }
}
