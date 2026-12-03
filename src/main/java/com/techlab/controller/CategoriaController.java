package com.techlab.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.techlab.dto.CategoriaResponse;
import com.techlab.service.CategoriaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@Tag(name = "Categorías", description = "Categorías de productos (las carga la migración V2)")
@RestController
@RequestMapping("/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Lista las categorías", description = "Ordenadas por nombre.")
    @GetMapping
    public List<CategoriaResponse> listar() {
        return categoriaService.listar();
    }
}
