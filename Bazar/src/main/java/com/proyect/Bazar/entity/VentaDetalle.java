package com.proyect.Bazar.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Línea de una venta: qué producto y cuántas unidades.
 *
 * Por qué existe esta entidad y no un @ManyToMany entre Venta y Producto:
 * la relación tiene un atributo propio —la cantidad—, y una relación con
 * atributos deja de ser un many-to-many simple. Con la tabla intermedia
 * implícita no había dónde guardar el "cuántos", así que un producto sólo
 * podía figurar una vez por venta y siempre se vendía de a una unidad.
 *
 * El unique constraint (codigo_venta, codigo_producto) conserva la garantía
 * que antes daba la PK compuesta: un producto aparece en una sola línea por
 * venta. Repetirlo ya no hace falta —para eso está la cantidad— y tenerlo
 * dos veces partiría el subtotal en dos filas que habría que sumar aparte.
 */
@Entity
@Table(
        name = "ventas_detalles",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_venta_producto",
                columnNames = {"codigo_venta", "codigo_producto"})
)
@Getter
@Setter
@NoArgsConstructor
public class VentaDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private Long idDetalle;

    /**
     * LAZY explícito: @ManyToOne es EAGER por defecto y traería la Venta
     * completa cada vez que se toca una línea.
     *
     * Sin cascade: el ciclo de vida lo maneja Venta, que es la dueña de la
     * colección (cascade = ALL + orphanRemoval del otro lado).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "codigo_venta", nullable = false)
    private Venta unaVenta;

    /**
     * Sin cascade a propósito: los productos existen por sí mismos y viven
     * más allá de la venta. Un cascade acá borraría productos del catálogo
     * al borrar una venta.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "codigo_producto", nullable = false)
    private Producto unProducto;

    /**
     * Double y no Integer para acompañar a Producto.cantidadDisponible, que
     * también es Double: si el stock admite medidas fraccionarias (por peso,
     * por metro), la venta tiene que poder expresarlas.
     */
    @Column(nullable = false)
    private Double cantidad;

    public VentaDetalle(Venta unaVenta, Producto unProducto, Double cantidad) {
        this.unaVenta = unaVenta;
        this.unProducto = unProducto;
        this.cantidad = cantidad;
    }

    /** Costo unitario congelado al momento de la consulta, por la cantidad. */
    public Double subtotal() {
        return unProducto.getCosto() * cantidad;
    }
}
