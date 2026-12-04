package com.techlab.dto;

import java.util.Locale;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear una cuenta. El rol no se recibe: toda cuenta nueva es USER.
 */
public record RegistroRequest(

        @Schema(example = "cliente@techlab.com")
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 100, message = "El email no puede tener más de {max} caracteres")
        String email,

        @Schema(description = "Entre 8 y 72 caracteres", example = "clave1234")
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 72, message = "La contraseña tiene que tener entre {min} y {max} caracteres")
        String password) {

    public RegistroRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
