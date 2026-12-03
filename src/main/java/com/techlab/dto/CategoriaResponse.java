package com.techlab.dto;

import com.techlab.model.Categoria;

import io.swagger.v3.oas.annotations.media.Schema;

public record CategoriaResponse(
        @Schema(example = "5") Long id,
        @Schema(example = "Periféricos") String nombre) {

    public static CategoriaResponse desde(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre());
    }
}
