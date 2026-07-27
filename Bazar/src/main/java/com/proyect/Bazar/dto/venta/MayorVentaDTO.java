package com.proyect.Bazar.dto.venta;

/**
 * Requerimiento: GET /ventas/mayor_venta
 * -> codigo_venta, total, cantidad de productos, nombre y apellido del cliente.
 *
 * Es un DTO "plano" hecho a medida del endpoint: no reutiliza VentaResponseDTO
 * porque la consigna pide exactamente estos campos y nada más.
 */
public record MayorVentaDTO(
        Long codigoVenta,
        Double total,
        /** Unidades vendidas: suma de las cantidades, no cantidad de líneas. */
        Double cantidadProductos,
        String nombreCliente,
        String apellidoCliente
) {
}
