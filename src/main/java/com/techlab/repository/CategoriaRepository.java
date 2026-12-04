package com.techlab.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.techlab.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    // La intercalación de la tabla (utf8mb4_0900_ai_ci) hace que la comparación
    // no distinga mayúsculas ni acentos: "audio" y "Áudio" cuentan como repetidos.
    boolean existsByNombre(String nombre);

    boolean existsByNombreAndIdNot(String nombre, Long id);
}
