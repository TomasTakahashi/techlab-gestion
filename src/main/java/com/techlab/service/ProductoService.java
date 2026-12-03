package com.techlab.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.techlab.dto.ProductoRequest;
import com.techlab.dto.ProductoResponse;
import com.techlab.exception.ProductoDuplicadoException;
import com.techlab.exception.ProductoNoEncontradoException;
import com.techlab.model.Producto;
import com.techlab.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductoService {

    private static final Sort ORDEN_POR_NOMBRE = Sort.by("nombre");

    private final ProductoRepository productoRepository;

    public List<ProductoResponse> listar() {
        return productoRepository.findAll(ORDEN_POR_NOMBRE).stream()
                .map(ProductoResponse::desde)
                .toList();
    }

    public List<ProductoResponse> buscarPorNombre(String texto) {
        return productoRepository.findByNombreContainingIgnoreCase(texto, ORDEN_POR_NOMBRE).stream()
                .map(ProductoResponse::desde)
                .toList();
    }

    public ProductoResponse buscarPorId(Long id) {
        return ProductoResponse.desde(obtener(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest datos) {
        if (productoRepository.existsByNombre(datos.nombre())) {
            throw new ProductoDuplicadoException(datos.nombre());
        }
        Producto producto = new Producto(datos.nombre(), datos.precio(), datos.stock());
        return ProductoResponse.desde(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest datos) {
        Producto producto = obtener(id);
        // El duplicado se controla antes de modificar la entidad: si se modificara primero,
        // la consulta forzaría el UPDATE y fallaría la restricción UNIQUE de la base.
        if (productoRepository.existsByNombreAndIdNot(datos.nombre(), id)) {
            throw new ProductoDuplicadoException(datos.nombre());
        }
        producto.setNombre(datos.nombre());
        producto.setPrecio(datos.precio());
        producto.setStock(datos.stock());
        return ProductoResponse.desde(producto);
    }

    @Transactional
    public void eliminar(Long id) {
        productoRepository.delete(obtener(id));
    }

    private Producto obtener(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ProductoNoEncontradoException(id));
    }
}
