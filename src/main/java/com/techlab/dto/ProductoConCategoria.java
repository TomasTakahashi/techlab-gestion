package com.techlab.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Vista plana de un producto con el nombre de su categoría. La arma directamente la
 * consulta JPQL del repositorio, trayendo solo las columnas necesarias.
 */
public record ProductoConCategoria(
        @Schema(example = "1") Long id,
        @Schema(example = "Mouse inalámbrico") String nombre,
        @Schema(example = "15000.50") BigDecimal precio,
        @Schema(example = "10") int stock,
        @Schema(description = "Nombre de la categoría", example = "Periféricos") String categoria) {
}
