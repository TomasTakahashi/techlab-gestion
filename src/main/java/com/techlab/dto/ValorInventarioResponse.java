package com.techlab.dto;

import java.math.BigDecimal;

/**
 * Valor total del inventario: la suma de precio × stock de todos los productos.
 */
public record ValorInventarioResponse(BigDecimal valorInventario) {
}
