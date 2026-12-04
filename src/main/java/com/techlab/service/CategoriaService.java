package com.techlab.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.techlab.dto.CategoriaRequest;
import com.techlab.dto.CategoriaResponse;
import com.techlab.exception.CategoriaConProductosException;
import com.techlab.exception.CategoriaDuplicadaException;
import com.techlab.exception.CategoriaNoEncontradaException;
import com.techlab.model.Categoria;
import com.techlab.repository.CategoriaRepository;
import com.techlab.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll(Sort.by("nombre")).stream()
                .map(CategoriaResponse::desde)
                .toList();
    }

    public CategoriaResponse buscarPorId(Long id) {
        return CategoriaResponse.desde(obtener(id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest datos) {
        if (categoriaRepository.existsByNombre(datos.nombre())) {
            throw new CategoriaDuplicadaException(datos.nombre());
        }
        return CategoriaResponse.desde(categoriaRepository.save(new Categoria(datos.nombre())));
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest datos) {
        Categoria categoria = obtener(id);
        // Igual que en productos: el duplicado se controla antes de modificar la entidad.
        if (categoriaRepository.existsByNombreAndIdNot(datos.nombre(), id)) {
            throw new CategoriaDuplicadaException(datos.nombre());
        }
        categoria.setNombre(datos.nombre());
        return CategoriaResponse.desde(categoria);
    }

    /**
     * Una categoría con productos no se elimina: cada producto tiene que pertenecer
     * a una categoría. Primero hay que mover o eliminar esos productos.
     */
    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = obtener(id);
        long cantidadProductos = productoRepository.countByCategoriaId(id);
        if (cantidadProductos > 0) {
            throw new CategoriaConProductosException(categoria.getNombre(), cantidadProductos);
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria obtener(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new CategoriaNoEncontradaException(id));
    }
}
