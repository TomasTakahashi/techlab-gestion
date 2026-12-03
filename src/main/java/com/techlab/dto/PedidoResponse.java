package com.techlab.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.techlab.model.EstadoPedido;
import com.techlab.model.Pedido;

public record PedidoResponse(Long id, LocalDateTime fecha, EstadoPedido estado, BigDecimal total,
        List<LineaPedidoResponse> lineas) {

    public static PedidoResponse desde(Pedido pedido) {
        return new PedidoResponse(pedido.getId(), pedido.getFecha(), pedido.getEstado(), pedido.getTotal(),
                pedido.getLineas().stream().map(LineaPedidoResponse::desde).toList());
    }
}
