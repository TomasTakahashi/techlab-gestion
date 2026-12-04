package com.techlab.dto;

import java.time.Instant;

import com.techlab.model.Rol;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Token para enviar en el header "Authorization: Bearer <token>" de las peticiones protegidas.
 */
public record AuthResponse(
        @Schema(description = "Token JWT") String token,
        @Schema(example = "Bearer") String tipo,
        @Schema(description = "Fecha y hora (UTC) en que vence el token") Instant vence,
        @Schema(example = "cliente@techlab.com") String email,
        Rol rol) {
}
