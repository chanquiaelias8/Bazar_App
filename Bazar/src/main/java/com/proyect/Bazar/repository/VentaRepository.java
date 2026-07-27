package com.proyect.Bazar.repository;

import com.proyect.Bazar.entity.Venta;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {

    /*
     * Las consultas con JOIN FETCH traen venta + cliente + líneas + productos en
     * UNA query. Sin ellas, listar 50 ventas dispara 1 query por la lista + 50
     * por los clientes + 50 por los detalles + 1 por el producto de cada
     * detalle (el problema N+1).
     *
     * Hay que hacer fetch de detalles Y de detalles.unProducto: traer sólo los
     * detalles dejaría cada producto como proxy lazy, y el mapper —que corre
     * dentro de la transacción pero recorre las líneas una por una— volvería a
     * la base por cada uno.
     *
     * El DISTINCT es necesario porque el JOIN con las líneas devuelve una fila
     * por cada una: una venta con 3 líneas aparecería 3 veces.
     */

    @Query("""
            SELECT DISTINCT v FROM Venta v
            LEFT JOIN FETCH v.unCliente
            LEFT JOIN FETCH v.detalles d
            LEFT JOIN FETCH d.unProducto
            """)
    List<Venta> findAllConDetalle();

    @Query("""
            SELECT DISTINCT v FROM Venta v
            LEFT JOIN FETCH v.unCliente
            LEFT JOIN FETCH v.detalles d
            LEFT JOIN FETCH d.unProducto
            WHERE v.codigoVenta = :codigoVenta
            """)
    Optional<Venta> findByIdConDetalle(@Param("codigoVenta") Long codigoVenta);

    @Query("""
            SELECT DISTINCT v FROM Venta v
            LEFT JOIN FETCH v.unCliente
            LEFT JOIN FETCH v.detalles d
            LEFT JOIN FETCH d.unProducto
            WHERE v.fechaVenta = :fecha
            """)
    List<Venta> findByFechaVentaConDetalle(@Param("fecha") LocalDate fecha);

    /*
     * Requerimiento: resumen del día. Dos agregaciones simples en vez de una
     * query que devuelva Object[] o una constructor expression: se leen mejor,
     * no hay casteos y el costo extra de una segunda query es despreciable.
     * COALESCE evita que SUM() devuelva null cuando no hubo ventas ese día.
     */

    @Query("SELECT COALESCE(SUM(v.total), 0.0) FROM Venta v WHERE v.fechaVenta = :fecha")
    Double sumTotalByFechaVenta(@Param("fecha") LocalDate fecha);

    long countByFechaVenta(LocalDate fecha);

    /**
     * Requerimiento: mayor venta. Devuelve sólo el ID, ordenado por total desc.
     *
     * Por qué no un JOIN FETCH con LIMIT directamente: mezclar JOIN FETCH de una
     * colección con paginación obliga a Hibernate a traer TODAS las filas y
     * paginar en memoria (te avisa con un warning). Peor: el LIMIT se aplicaría
     * a las filas del join, no a las ventas. Se resuelve en dos pasos:
     * primero el ID, después el fetch completo por ID.
     */
    @Query("SELECT v.codigoVenta FROM Venta v ORDER BY v.total DESC")
    List<Long> findCodigosOrdenadosPorTotalDesc(Pageable pageable);

    /** Para bloquear el borrado de un cliente que ya tiene ventas registradas. */
    boolean existsByUnClienteIdCliente(Long idCliente);

    /** Para bloquear el borrado de un producto que ya figura en alguna venta. */
    boolean existsByDetallesUnProductoCodigoProducto(Long codigoProducto);
}
