package com.techlab.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.techlab.config.OpenApiConfig;
import com.techlab.dto.ProductoConCategoria;
import com.techlab.dto.ProductoRequest;
import com.techlab.dto.ProductoResponse;
import com.techlab.dto.ValorInventarioResponse;
import com.techlab.service.ProductoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Productos", description = "Catálogo de productos. Las consultas son públicas; "
        + "crear, modificar y eliminar requiere el rol ADMIN")
@RestController
@RequestMapping("/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;

    @Operation(summary = "Lista los productos",
            description = "Ordenados por nombre. Con el parámetro nombre, solo los que lo contienen "
                    + "(sin distinguir mayúsculas ni acentos).")
    @GetMapping
    public List<ProductoResponse> listar(
            @Parameter(description = "Texto a buscar en el nombre", example = "tecla")
            @RequestParam(required = false) String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return productoService.listar();
        }
        return productoService.buscarPorNombre(nombre.strip());
    }

    @Operation(summary = "Lista los productos de una categoría",
            description = "Por el nombre de la categoría. Si no tiene productos o no existe, devuelve una lista vacía.")
    @GetMapping("/categoria/{categoria}")
    public List<ProductoResponse> listarPorCategoria(
            @Parameter(description = "Nombre de la categoría", example = "Periféricos")
            @PathVariable String categoria) {
        return productoService.listarPorCategoria(categoria);
    }

    @Operation(summary = "Lista los productos con el nombre de su categoría",
            description = "Listado plano armado con una consulta JPQL.")
    @GetMapping("/con-categoria")
    public List<ProductoConCategoria> listarConCategoria() {
        return productoService.listarConCategoria();
    }

    @Operation(summary = "Calcula el valor total del inventario", description = "Suma de precio × stock de todos los productos.")
    @GetMapping("/valor-inventario")
    public ValorInventarioResponse calcularValorInventario() {
        return productoService.calcularValorInventario();
    }

    @Operation(summary = "Busca un producto por su ID")
    @ApiResponse(responseCode = "200", description = "Producto encontrado")
    @ApiResponse(responseCode = "400", description = "El ID no es un número")
    @ApiResponse(responseCode = "404", description = "El producto no existe")
    @GetMapping("/{id}")
    public ProductoResponse buscarPorId(@PathVariable Long id) {
        return productoService.buscarPorId(id);
    }

    @Operation(summary = "Crea un producto")
    @ApiResponse(responseCode = "201", description = "Producto creado; el header Location tiene su URL")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "La categoría no existe")
    @ApiResponse(responseCode = "409", description = "Ya existe un producto con ese nombre")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "Requiere el rol ADMIN")
    @SecurityRequirement(name = OpenApiConfig.SEGURIDAD)
    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest datos) {
        ProductoResponse creado = productoService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @Operation(summary = "Actualiza un producto")
    @ApiResponse(responseCode = "200", description = "Producto actualizado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "El producto o la categoría no existen")
    @ApiResponse(responseCode = "409", description = "Ya existe otro producto con ese nombre")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "Requiere el rol ADMIN")
    @SecurityRequirement(name = OpenApiConfig.SEGURIDAD)
    @PutMapping("/{id}")
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest datos) {
        return productoService.actualizar(id, datos);
    }

    @Operation(summary = "Elimina un producto")
    @ApiResponse(responseCode = "204", description = "Producto eliminado")
    @ApiResponse(responseCode = "404", description = "El producto no existe")
    @ApiResponse(responseCode = "409", description = "El producto figura en pedidos y no se puede eliminar")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "Requiere el rol ADMIN")
    @SecurityRequirement(name = OpenApiConfig.SEGURIDAD)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
    }
}
