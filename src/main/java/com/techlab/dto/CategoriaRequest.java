package com.techlab.dto;

import com.techlab.model.Categoria;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos que el cliente envía para crear o renombrar una categoría.
 */
public record CategoriaRequest(

        @Schema(description = "Nombre de la categoría; no se puede repetir", example = "Gaming")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = Categoria.LARGO_MAXIMO_NOMBRE, message = "El nombre no puede tener más de {max} caracteres")
        String nombre) {

    public CategoriaRequest {
        nombre = nombre == null ? null : nombre.strip();
    }
}
