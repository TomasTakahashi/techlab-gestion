package com.techlab.dto;

import java.math.BigDecimal;

import com.techlab.model.Producto;

import io.swagger.v3.oas.annotations.media.Schema;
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

        @Schema(description = "Nombre del producto; no se puede repetir", example = "Mouse inalámbrico")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = Producto.LARGO_MAXIMO_NOMBRE, message = "El nombre no puede tener más de {max} caracteres")
        String nombre,

        @Schema(description = "Precio en pesos, con hasta 2 decimales", example = "15000.50")
        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio debe ser mayor que cero")
        @Digits(integer = Producto.ENTEROS_PRECIO, fraction = Producto.DECIMALES_PRECIO,
                message = "El precio admite hasta {integer} dígitos enteros y {fraction} decimales")
        BigDecimal precio,

        @Schema(description = "Unidades disponibles", example = "10")
        @NotNull(message = "El stock es obligatorio")
        @PositiveOrZero(message = "El stock no puede ser negativo")
        Integer stock,

        @Schema(description = "ID de la categoría (ver GET /categorias)", example = "5")
        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId) {

    public ProductoRequest {
        // Se normaliza en la entrada para que la validación y el control de duplicados
        // trabajen sobre el mismo nombre que se va a guardar.
        nombre = nombre == null ? null : nombre.strip();
    }
}
