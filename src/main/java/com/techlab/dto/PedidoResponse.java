package com.techlab.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.techlab.model.EstadoPedido;
import com.techlab.model.Pedido;

import io.swagger.v3.oas.annotations.media.Schema;

public record PedidoResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "2026-12-03T19:45:00") LocalDateTime fecha,
        EstadoPedido estado,
        @Schema(description = "Suma de los subtotales de las líneas", example = "30001.00") BigDecimal total,
        List<LineaPedidoResponse> lineas) {

    public static PedidoResponse desde(Pedido pedido) {
        return new PedidoResponse(pedido.getId(), pedido.getFecha(), pedido.getEstado(), pedido.getTotal(),
                pedido.getLineas().stream().map(LineaPedidoResponse::desde).toList());
    }
}
