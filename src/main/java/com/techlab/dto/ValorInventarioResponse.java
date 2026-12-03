package com.techlab.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Valor total del inventario: la suma de precio × stock de todos los productos.
 */
public record ValorInventarioResponse(
        @Schema(description = "Suma de precio × stock, en pesos", example = "496000.00") BigDecimal valorInventario) {
}
