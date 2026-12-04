package com.techlab.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import com.techlab.exception.PedidoYaCanceladoException;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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

    @Enumerated(EnumType.STRING)
    private EstadoPedido estado;

    /** Quien hizo el pedido. Es null solo en pedidos anteriores a la autenticación. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    @ToString.Exclude
    private Usuario usuario;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @ToString.Exclude
    private List<LineaPedido> lineas = new ArrayList<>();

    public Pedido(LocalDateTime fecha, Usuario usuario) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha del pedido es obligatoria");
        }
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario del pedido es obligatorio");
        }
        this.fecha = fecha;
        this.usuario = usuario;
        this.estado = EstadoPedido.CONFIRMADO;
    }

    public boolean perteneceA(String email) {
        return usuario != null && usuario.getEmail().equals(email);
    }

    /** Agrega un producto al pedido y descuenta su stock en la misma operación. */
    public void agregarLinea(Producto producto, int cantidad) {
        producto.descontarStock(cantidad);
        lineas.add(new LineaPedido(this, producto, cantidad));
    }

    /** Cancela el pedido y devuelve al stock las unidades de cada línea. */
    public void cancelar() {
        if (estado == EstadoPedido.CANCELADO) {
            throw new PedidoYaCanceladoException(id);
        }
        for (LineaPedido linea : lineas) {
            linea.getProducto().reponerStock(linea.getCantidad());
        }
        estado = EstadoPedido.CANCELADO;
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
