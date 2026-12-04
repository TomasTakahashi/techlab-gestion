package com.techlab.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.techlab.model.Pedido;

import jakarta.persistence.LockModeType;

/**
 * Las consultas traen las líneas y sus productos en la misma consulta (@EntityGraph),
 * porque la respuesta de un pedido siempre los incluye.
 */
public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @Override
    @EntityGraph(attributePaths = {"lineas", "lineas.producto", "usuario"})
    List<Pedido> findAll(Sort sort);

    @Override
    @EntityGraph(attributePaths = {"lineas", "lineas.producto", "usuario"})
    Optional<Pedido> findById(Long id);

    @EntityGraph(attributePaths = {"lineas", "lineas.producto", "usuario"})
    List<Pedido> findByUsuarioEmail(String email, Sort sort);

    /**
     * Trae el pedido bloqueando su fila hasta el final de la transacción: si llegan dos
     * cancelaciones a la vez, la segunda espera y ve el pedido ya cancelado.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> findByIdParaActualizar(Long id);

    /** ¿Hay algún pedido con una línea de este producto? */
    boolean existsByLineasProductoId(Long productoId);
}
