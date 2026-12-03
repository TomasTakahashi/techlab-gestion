package com.techlab.dto;

import java.math.BigDecimal;

import com.techlab.model.Producto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Datos de un producto que la API devuelve al cliente.
 */
public record ProductoResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Mouse inalámbrico") String nombre,
        @Schema(description = "Precio en pesos", example = "15000.50") BigDecimal precio,
        @Schema(example = "10") int stock,
        CategoriaResponse categoria) {

    public static ProductoResponse desde(Producto producto) {
        return new ProductoResponse(producto.getId(), producto.getNombre(), producto.getPrecio(),
                producto.getStock(), CategoriaResponse.desde(producto.getCategoria()));
    }
}
