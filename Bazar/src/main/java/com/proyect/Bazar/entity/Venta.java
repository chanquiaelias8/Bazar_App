package com.proyect.Bazar.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ventas")
@Getter
@Setter
@NoArgsConstructor
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo_venta")
    private Long codigoVenta;

    @Column(name = "fecha_venta", nullable = false)
    private LocalDate fechaVenta;

    /** Calculado por el service a partir de los productos; nunca llega del cliente. */
    @Column(nullable = false)
    private Double total;

    /**
     * LAZY explícito: @ManyToOne es EAGER por defecto, y eso significa que
     * cada vez que traés una Venta, Hibernate trae también al Cliente,
     * la necesites o no.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente unCliente;

    /**
     * Líneas de la venta: cada una con su producto y su cantidad.
     *
     * Antes esto era un @ManyToMany directo contra Producto, pero esa tabla
     * intermedia no tenía dónde guardar la cantidad: un producto podía figurar
     * una sola vez por venta y siempre se descontaba una unidad. VentaDetalle
     * modela la relación con su atributo propio.
     *
     * cascade = ALL + orphanRemoval: las líneas no tienen sentido sin la venta,
     * así que se guardan y se borran con ella. Quitar un VentaDetalle de esta
     * lista lo elimina de la base — es lo que permite que actualizar() sólo
     * tenga que limpiar la colección.
     */
    @OneToMany(mappedBy = "unaVenta", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    private List<VentaDetalle> detalles = new ArrayList<>();

    /** Mantiene los dos lados de la relación en sincronía. */
    public void agregarDetalle(Producto producto, Double cantidad) {
        detalles.add(new VentaDetalle(this, producto, cantidad));
    }
}
