package com.techlab.dto;

import java.util.Locale;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @Schema(example = "admin@techlab.com")
        @NotBlank(message = "El email es obligatorio")
        String email,

        @Schema(example = "admin1234")
        @NotBlank(message = "La contraseña es obligatoria")
        String password) {

    public LoginRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
