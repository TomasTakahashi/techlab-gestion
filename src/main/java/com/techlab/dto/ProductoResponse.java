package com.techlab.dto;

import java.math.BigDecimal;

import com.techlab.model.Producto;

/**
 * Datos de un producto que la API devuelve al cliente.
 */
public record ProductoResponse(Long id, String nombre, BigDecimal precio, int stock, CategoriaResponse categoria) {

    public static ProductoResponse desde(Producto producto) {
        return new ProductoResponse(producto.getId(), producto.getNombre(), producto.getPrecio(),
                producto.getStock(), CategoriaResponse.desde(producto.getCategoria()));
    }
}
