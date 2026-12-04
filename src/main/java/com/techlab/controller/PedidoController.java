package com.techlab.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.techlab.config.OpenApiConfig;
import com.techlab.dto.PedidoRequest;
import com.techlab.dto.PedidoResponse;
import com.techlab.security.UsuarioActual;
import com.techlab.service.PedidoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Tag(name = "Pedidos", description = "Pedidos de clientes, con control de stock. Requieren iniciar sesión")
@SecurityRequirement(name = OpenApiConfig.SEGURIDAD)
@ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
@RestController
@RequestMapping("/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;

    @Operation(summary = "Lista los pedidos",
            description = "Del más reciente al más antiguo. El ADMIN ve todos; cada cliente, solo los suyos.")
    @ApiResponse(responseCode = "200", description = "Pedidos visibles para el usuario")
    @GetMapping
    public List<PedidoResponse> listar(@Parameter(hidden = true) @AuthenticationPrincipal UserDetails usuario) {
        return pedidoService.listar(UsuarioActual.desde(usuario));
    }

    @Operation(summary = "Busca un pedido por su ID")
    @ApiResponse(responseCode = "200", description = "Pedido encontrado")
    @ApiResponse(responseCode = "404", description = "El pedido no existe o es de otro cliente")
    @GetMapping("/{id}")
    public PedidoResponse buscarPorId(@PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails usuario) {
        return pedidoService.buscarPorId(id, UsuarioActual.desde(usuario));
    }

    @Operation(summary = "Crea un pedido",
            description = "Descuenta el stock de cada producto en una sola transacción: si un ítem falla, "
                    + "no se descuenta nada.")
    @ApiResponse(responseCode = "201", description = "Pedido creado; el header Location tiene su URL")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, stock insuficiente o producto repetido")
    @ApiResponse(responseCode = "404", description = "Un producto del pedido no existe")
    @PostMapping
    public ResponseEntity<PedidoResponse> crear(@Valid @RequestBody PedidoRequest datos,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails usuario) {
        PedidoResponse creado = pedidoService.crear(datos, UsuarioActual.desde(usuario));
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @Operation(summary = "Cancela un pedido", description = "Repone el stock de sus productos.")
    @ApiResponse(responseCode = "200", description = "Pedido cancelado")
    @ApiResponse(responseCode = "404", description = "El pedido no existe o es de otro cliente")
    @ApiResponse(responseCode = "409", description = "El pedido ya estaba cancelado")
    @PutMapping("/{id}/cancelar")
    public PedidoResponse cancelar(@PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails usuario) {
        return pedidoService.cancelar(id, UsuarioActual.desde(usuario));
    }
}
