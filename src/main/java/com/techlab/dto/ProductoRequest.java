package com.techlab.dto;

import java.math.BigDecimal;

import com.techlab.model.Producto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Datos que el cliente envía para crear o actualizar un producto.
 */
public record ProductoRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = Producto.LARGO_MAXIMO_NOMBRE, message = "El nombre no puede tener más de {max} caracteres")
        String nombre,

        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio debe ser mayor que cero")
        @Digits(integer = Producto.ENTEROS_PRECIO, fraction = Producto.DECIMALES_PRECIO,
                message = "El precio admite hasta {integer} dígitos enteros y {fraction} decimales")
        BigDecimal precio,

        @NotNull(message = "El stock es obligatorio")
        @PositiveOrZero(message = "El stock no puede ser negativo")
        Integer stock,

        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId) {

    public ProductoRequest {
        // Se normaliza en la entrada para que la validación y el control de duplicados
        // trabajen sobre el mismo nombre que se va a guardar.
        nombre = nombre == null ? null : nombre.strip();
    }
}
