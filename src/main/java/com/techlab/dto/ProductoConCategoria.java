package com.techlab.dto;

import java.math.BigDecimal;

/**
 * Vista plana de un producto con el nombre de su categoría. La arma directamente la
 * consulta JPQL del repositorio, trayendo solo las columnas necesarias.
 */
public record ProductoConCategoria(Long id, String nombre, BigDecimal precio, int stock, String categoria) {
}
