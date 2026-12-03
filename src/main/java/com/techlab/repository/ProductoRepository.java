package com.techlab.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.techlab.dto.ProductoConCategoria;
import com.techlab.model.Producto;

/**
 * Las consultas que devuelven listas traen la categoría en la misma consulta
 * (@EntityGraph) para no hacer una consulta extra por cada producto.
 */
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    @Override
    @EntityGraph(attributePaths = "categoria")
    List<Producto> findAll(Sort sort);

    @EntityGraph(attributePaths = "categoria")
    List<Producto> findByNombreContainingIgnoreCase(String texto, Sort sort);

    @EntityGraph(attributePaths = "categoria")
    List<Producto> findByCategoriaNombre(String nombreCategoria, Sort sort);

    boolean existsByNombre(String nombre);

    boolean existsByNombreAndIdNot(String nombre, Long id);

    /** Suma de precio × stock de todos los productos; 0 si no hay productos. */
    @Query("SELECT COALESCE(SUM(p.precio * p.stock), 0) FROM Producto p")
    BigDecimal calcularValorInventario();

    @Query("""
            SELECT new com.techlab.dto.ProductoConCategoria(p.id, p.nombre, p.precio, p.stock, c.nombre)
            FROM Producto p JOIN p.categoria c
            ORDER BY p.nombre
            """)
    List<ProductoConCategoria> listarConCategoria();
}
