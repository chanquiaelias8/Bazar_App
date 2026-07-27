package com.proyect.Bazar.mapper;

import com.proyect.Bazar.dto.producto.ProductoRequestDTO;
import com.proyect.Bazar.dto.producto.ProductoResponseDTO;
import com.proyect.Bazar.entity.Producto;
import org.springframework.stereotype.Component;

/**
 * Traduce entre la entidad Producto y sus DTOs.
 * Es un @Component (no una clase de métodos static) para poder inyectarlo
 * en el service y mockearlo en los tests.
 */
@Component
public class ProductoMapper {

    /** DTO de entrada -> entidad nueva (sin id, lo asigna la base). */
    public Producto toEntity(ProductoRequestDTO dto) {
        Producto producto = new Producto();
        producto.setNombre(dto.nombre());
        producto.setMarca(dto.marca());
        producto.setCosto(dto.costo());
        producto.setCantidadDisponible(dto.cantidadDisponible());
        return producto;
    }

    /**
     * Vuelca el DTO sobre una entidad YA existente (caso PUT).
     * Clave: no crea un objeto nuevo ni toca el id, así el producto
     * sigue siendo la misma fila y Hibernate hace UPDATE en vez de INSERT.
     */
    public void updateEntity(Producto producto, ProductoRequestDTO dto) {
        producto.setNombre(dto.nombre());
        producto.setMarca(dto.marca());
        producto.setCosto(dto.costo());
        producto.setCantidadDisponible(dto.cantidadDisponible());
    }

    /** Entidad -> DTO de salida. */
    public ProductoResponseDTO toResponse(Producto producto) {
        return new ProductoResponseDTO(
                producto.getCodigoProducto(),
                producto.getNombre(),
                producto.getMarca(),
                producto.getCosto(),
                producto.getCantidadDisponible());
    }
}
