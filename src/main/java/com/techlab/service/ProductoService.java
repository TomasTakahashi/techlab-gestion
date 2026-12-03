package com.techlab.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.techlab.dto.ProductoConCategoria;
import com.techlab.dto.ProductoRequest;
import com.techlab.dto.ProductoResponse;
import com.techlab.dto.ValorInventarioResponse;
import com.techlab.exception.CategoriaNoEncontradaException;
import com.techlab.exception.ProductoConPedidosException;
import com.techlab.exception.ProductoDuplicadoException;
import com.techlab.exception.ProductoNoEncontradoException;
import com.techlab.model.Categoria;
import com.techlab.model.Producto;
import com.techlab.repository.CategoriaRepository;
import com.techlab.repository.PedidoRepository;
import com.techlab.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductoService {

    private static final Sort ORDEN_POR_NOMBRE = Sort.by("nombre");

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final PedidoRepository pedidoRepository;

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

    /** Productos de una categoría, por su nombre (sin distinguir mayúsculas ni acentos). */
    public List<ProductoResponse> listarPorCategoria(String nombreCategoria) {
        return productoRepository.findByCategoriaNombre(nombreCategoria, ORDEN_POR_NOMBRE).stream()
                .map(ProductoResponse::desde)
                .toList();
    }

    public List<ProductoConCategoria> listarConCategoria() {
        return productoRepository.listarConCategoria();
    }

    public ValorInventarioResponse calcularValorInventario() {
        BigDecimal valor = productoRepository.calcularValorInventario()
                .setScale(Producto.DECIMALES_PRECIO, RoundingMode.UNNECESSARY);
        return new ValorInventarioResponse(valor);
    }

    public ProductoResponse buscarPorId(Long id) {
        return ProductoResponse.desde(obtener(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest datos) {
        if (productoRepository.existsByNombre(datos.nombre())) {
            throw new ProductoDuplicadoException(datos.nombre());
        }
        Categoria categoria = obtenerCategoria(datos.categoriaId());
        Producto producto = new Producto(datos.nombre(), datos.precio(), datos.stock(), categoria);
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
        producto.setCategoria(obtenerCategoria(datos.categoriaId()));
        return ProductoResponse.desde(producto);
    }

    /**
     * Un producto que figura en pedidos no se elimina: los pedidos tienen que conservar
     * a qué producto corresponde cada línea.
     */
    @Transactional
    public void eliminar(Long id) {
        Producto producto = obtener(id);
        if (pedidoRepository.existsByLineasProductoId(id)) {
            throw new ProductoConPedidosException(producto.getNombre());
        }
        productoRepository.delete(producto);
    }

    private Producto obtener(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ProductoNoEncontradoException(id));
    }

    private Categoria obtenerCategoria(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new CategoriaNoEncontradaException(id));
    }
}
