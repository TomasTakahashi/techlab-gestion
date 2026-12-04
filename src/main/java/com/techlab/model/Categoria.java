package com.techlab.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Categoría de productos. Las categorías iniciales las carga la migración V2;
 * el ADMIN puede crear, renombrar y eliminar categorías desde la API.
 */
@Entity
@Table(name = "categorias")
@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Categoria {

    public static final int LARGO_MAXIMO_NOMBRE = 50;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;

    public Categoria(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    public void setNombre(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    private static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        String nombreNormalizado = nombre.strip();
        if (nombreNormalizado.length() > LARGO_MAXIMO_NOMBRE) {
            throw new IllegalArgumentException(
                    "El nombre no puede tener más de " + LARGO_MAXIMO_NOMBRE + " caracteres");
        }
        return nombreNormalizado;
    }
}
