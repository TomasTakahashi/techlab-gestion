package com.techlab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Un producto y la cantidad que se quiere comprar.
 */
public record ItemPedidoRequest(

        @Schema(description = "ID del producto", example = "1")
        @NotNull(message = "El producto es obligatorio")
        Long productoId,

        @Schema(description = "Unidades a comprar", example = "2")
        @NotNull(message = "La cantidad es obligatoria")
        @Positive(message = "La cantidad debe ser mayor que cero")
        Integer cantidad) {
}
