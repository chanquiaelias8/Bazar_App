package com.proyect.Bazar.dto.producto;

/**
 * DTO de salida. Es el único "contrato" que ve el cliente de la API:
 * la entidad Producto puede cambiar sin romper a quien consume el endpoint.
 */
public record ProductoResponseDTO(
        Long codigoProducto,
        String nombre,
        String marca,
        Double costo,
        Double cantidadDisponible
) {
}
