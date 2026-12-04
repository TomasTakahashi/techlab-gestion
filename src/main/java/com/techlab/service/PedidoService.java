package com.techlab.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.techlab.dto.ItemPedidoRequest;
import com.techlab.dto.PedidoRequest;
import com.techlab.dto.PedidoResponse;
import com.techlab.exception.PedidoNoEncontradoException;
import com.techlab.exception.ProductoNoEncontradoException;
import com.techlab.exception.ProductoRepetidoEnPedidoException;
import com.techlab.model.Pedido;
import com.techlab.model.Producto;
import com.techlab.model.Usuario;
import com.techlab.repository.PedidoRepository;
import com.techlab.repository.ProductoRepository;
import com.techlab.repository.UsuarioRepository;
import com.techlab.security.UsuarioActual;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PedidoService {

    private static final Sort MAS_RECIENTES_PRIMERO = Sort.by(Sort.Direction.DESC, "fecha", "id");

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    /** El ADMIN ve todos los pedidos; cada cliente, solo los suyos. */
    public List<PedidoResponse> listar(UsuarioActual actual) {
        List<Pedido> pedidos = actual.admin()
                ? pedidoRepository.findAll(MAS_RECIENTES_PRIMERO)
                : pedidoRepository.findByUsuarioEmail(actual.email(), MAS_RECIENTES_PRIMERO);
        return pedidos.stream()
                .map(PedidoResponse::desde)
                .toList();
    }

    public PedidoResponse buscarPorId(Long id, UsuarioActual actual) {
        Pedido pedido = obtener(id);
        verificarAcceso(pedido, actual);
        return PedidoResponse.desde(pedido);
    }

    /**
     * Crea el pedido y descuenta el stock de cada producto. Todo ocurre en una sola
     * transacción: si un producto no existe o no tiene stock suficiente, se lanza la
     * excepción y se deshacen también los descuentos de los productos anteriores.
     */
    @Transactional
    public PedidoResponse crear(PedidoRequest datos, UsuarioActual actual) {
        Set<Long> ids = idsSinRepetidos(datos.items());
        Map<Long, Producto> productos = productoRepository.findAllByIdParaActualizar(ids).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        Usuario usuario = usuarioRepository.findByEmail(actual.email())
                .orElseThrow(() -> new IllegalStateException("No existe el usuario autenticado " + actual.email()));
        Pedido pedido = new Pedido(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), usuario);
        for (ItemPedidoRequest item : datos.items()) {
            Producto producto = productos.get(item.productoId());
            if (producto == null) {
                throw new ProductoNoEncontradoException(item.productoId());
            }
            pedido.agregarLinea(producto, item.cantidad());
        }
        return PedidoResponse.desde(pedidoRepository.save(pedido));
    }

    /**
     * Cancela el pedido y devuelve el stock. Se bloquean el pedido y sus productos, en ese
     * orden, para que no se crucen con otra cancelación ni con un pedido nuevo.
     */
    @Transactional
    public PedidoResponse cancelar(Long id, UsuarioActual actual) {
        Pedido pedido = pedidoRepository.findByIdParaActualizar(id)
                .orElseThrow(() -> new PedidoNoEncontradoException(id));
        verificarAcceso(pedido, actual);
        List<Long> idsProductos = pedido.getLineas().stream()
                .map(linea -> linea.getProducto().getId())
                .toList();
        productoRepository.findAllByIdParaActualizar(idsProductos);
        pedido.cancelar();
        return PedidoResponse.desde(pedido);
    }

    /**
     * Un cliente solo accede a sus pedidos. Para un pedido ajeno se responde "no encontrado"
     * (404) y no 403, para no revelar qué IDs de pedidos existen.
     */
    private static void verificarAcceso(Pedido pedido, UsuarioActual actual) {
        if (!actual.admin() && !pedido.perteneceA(actual.email())) {
            throw new PedidoNoEncontradoException(pedido.getId());
        }
    }

    private Pedido obtener(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new PedidoNoEncontradoException(id));
    }

    private static Set<Long> idsSinRepetidos(List<ItemPedidoRequest> items) {
        Set<Long> ids = new HashSet<>();
        for (ItemPedidoRequest item : items) {
            if (!ids.add(item.productoId())) {
                throw new ProductoRepetidoEnPedidoException(item.productoId());
            }
        }
        return ids;
    }
}
