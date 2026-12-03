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

import com.techlab.dto.ProductoConCategoria;
import com.techlab.dto.ProductoRequest;
import com.techlab.dto.ProductoResponse;
import com.techlab.dto.ValorInventarioResponse;
import com.techlab.service.ProductoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;

    /** Lista todos los productos o, si llega el parámetro nombre, los que lo contienen. */
    @GetMapping
    public List<ProductoResponse> listar(@RequestParam(required = false) String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return productoService.listar();
        }
        return productoService.buscarPorNombre(nombre.strip());
    }

    /** Productos de una categoría. Si la categoría no tiene productos (o no existe), devuelve []. */
    @GetMapping("/categoria/{categoria}")
    public List<ProductoResponse> listarPorCategoria(@PathVariable String categoria) {
        return productoService.listarPorCategoria(categoria);
    }

    /** Listado plano: cada producto con el nombre de su categoría (consulta JPQL con DTO). */
    @GetMapping("/con-categoria")
    public List<ProductoConCategoria> listarConCategoria() {
        return productoService.listarConCategoria();
    }

    @GetMapping("/valor-inventario")
    public ValorInventarioResponse calcularValorInventario() {
        return productoService.calcularValorInventario();
    }

    @GetMapping("/{id}")
    public ProductoResponse buscarPorId(@PathVariable Long id) {
        return productoService.buscarPorId(id);
    }

    @PostMapping
    public ResponseEntity<ProductoResponse> crear(@Valid @RequestBody ProductoRequest datos) {
        ProductoResponse creado = productoService.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @PutMapping("/{id}")
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest datos) {
        return productoService.actualizar(id, datos);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        productoService.eliminar(id);
    }
}
