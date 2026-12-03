package com.techlab.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Pedido de un cliente. Es la raíz del agregado: las líneas se crean, guardan y borran
 * siempre a través del pedido (cascade), nunca por separado.
 */
@Entity
@Table(name = "pedidos")
@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime fecha;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @ToString.Exclude
    private List<LineaPedido> lineas = new ArrayList<>();

    public Pedido(LocalDateTime fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha del pedido es obligatoria");
        }
        this.fecha = fecha;
    }

    /** Agrega un producto al pedido y descuenta su stock en la misma operación. */
    public void agregarLinea(Producto producto, int cantidad) {
        producto.descontarStock(cantidad);
        lineas.add(new LineaPedido(this, producto, cantidad));
    }

    public List<LineaPedido> getLineas() {
        return Collections.unmodifiableList(lineas);
    }

    public BigDecimal getTotal() {
        return lineas.stream()
                .map(LineaPedido::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
