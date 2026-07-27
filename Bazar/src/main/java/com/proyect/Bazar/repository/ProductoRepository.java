package com.proyect.Bazar.repository;

import com.proyect.Bazar.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /**
     * Requerimiento: GET /productos/falta_stock -> cantidad_disponible < 5.
     * Derivado del nombre del método; no hace falta @Query.
     * El umbral se pasa por parámetro para no dejar el 5 hardcodeado en la capa de datos.
     */
    List<Producto> findByCantidadDisponibleLessThan(Double cantidad);
}
