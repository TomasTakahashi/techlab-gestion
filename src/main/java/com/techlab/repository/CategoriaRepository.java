package com.techlab.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.techlab.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
}
