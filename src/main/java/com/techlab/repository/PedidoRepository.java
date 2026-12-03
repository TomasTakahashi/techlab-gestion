package com.techlab.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.techlab.model.Pedido;

/**
 * Las consultas traen las líneas y sus productos en la misma consulta (@EntityGraph),
 * porque la respuesta de un pedido siempre los incluye.
 */
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @Override
    @EntityGraph(attributePaths = {"lineas", "lineas.producto"})
    List<Pedido> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"lineas", "lineas.producto"})
    Optional<Pedido> findById(Long id);

    /** ¿Hay algún pedido con una línea de este producto? */
    boolean existsByLineasProductoId(Long productoId);
}
