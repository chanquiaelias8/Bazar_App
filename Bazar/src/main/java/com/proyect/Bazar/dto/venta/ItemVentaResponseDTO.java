package com.proyect.Bazar.dto.venta;

import com.proyect.Bazar.dto.producto.ProductoResponseDTO;

/**
 * Línea de la venta tal como se devuelve.
 *
 * El subtotal viaja calculado aunque sea costo × cantidad: es el mismo número
 * que ya se usó para armar el total, y hacer que cada consumidor lo recalcule
 * abre la puerta a que el front muestre una cifra distinta de la que el
 * backend guardó.
 */
public record ItemVentaResponseDTO(
        ProductoResponseDTO producto,
        Double cantidad,
        Double subtotal
) {
}
