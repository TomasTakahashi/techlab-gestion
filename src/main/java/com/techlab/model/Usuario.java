package com.techlab.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Table(name = "usuarios")
@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    /** Hash BCrypt de la contraseña. */
    @ToString.Exclude
    private String password;

    @Enumerated(EnumType.STRING)
    private Rol rol;

    public Usuario(String email, String passwordHasheada, Rol rol) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El email es obligatorio");
        }
        if (passwordHasheada == null || passwordHasheada.isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        if (rol == null) {
            throw new IllegalArgumentException("El rol es obligatorio");
        }
        this.email = email;
        this.password = passwordHasheada;
        this.rol = rol;
    }
}
