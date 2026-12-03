package com.techlab.model;

import java.math.BigDecimal;

import com.techlab.exception.StockInsuficienteException;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Table(name = "productos")
@Getter
@ToString
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Producto {

    public static final int LARGO_MAXIMO_NOMBRE = 100;
    public static final int ENTEROS_PRECIO = 10;
    public static final int DECIMALES_PRECIO = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private BigDecimal precio;
    private int stock;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    @ToString.Exclude
    private Categoria categoria;

    @Version
    private long version;

    public Producto(String nombre, BigDecimal precio, int stock, Categoria categoria) {
        this.nombre = validarNombre(nombre);
        this.precio = validarPrecio(precio);
        this.stock = validarStock(stock);
        this.categoria = validarCategoria(categoria);
    }

    public void setNombre(String nombre) {
        this.nombre = validarNombre(nombre);
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = validarPrecio(precio);
    }

    public void setStock(int stock) {
        this.stock = validarStock(stock);
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = validarCategoria(categoria);
    }

    /** Descuenta unidades vendidas; falla si no alcanza el stock disponible. */
    public void descontarStock(int cantidad) {
        validarCantidad(cantidad);
        if (cantidad > stock) {
            throw new StockInsuficienteException(nombre, stock, cantidad);
        }
        stock -= cantidad;
    }

    /** Devuelve unidades al stock (por ejemplo, al cancelar un pedido). */
    public void reponerStock(int cantidad) {
        validarCantidad(cantidad);
        stock += cantidad;
    }

    private static void validarCantidad(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }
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

    private static BigDecimal validarPrecio(BigDecimal precio) {
        if (precio == null) {
            throw new IllegalArgumentException("El precio es obligatorio");
        }
        if (precio.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero");
        }
        if (precio.precision() - precio.scale() > ENTEROS_PRECIO) {
            throw new IllegalArgumentException("El precio no puede tener más de " + ENTEROS_PRECIO + " dígitos enteros");
        }
        if (precio.stripTrailingZeros().scale() > DECIMALES_PRECIO) {
            throw new IllegalArgumentException("El precio no puede tener más de " + DECIMALES_PRECIO + " decimales");
        }
        return precio.setScale(DECIMALES_PRECIO);
    }

    private static int validarStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo");
        }
        return stock;
    }

    private static Categoria validarCategoria(Categoria categoria) {
        if (categoria == null) {
            throw new IllegalArgumentException("La categoría es obligatoria");
        }
        return categoria;
    }

}
