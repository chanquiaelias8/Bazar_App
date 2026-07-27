package com.proyect.Bazar.dto.venta;

import java.time.LocalDate;

/**
 * Requerimiento: GET /ventas/{fecha_venta}
 * -> monto total recaudado y cantidad de ventas de ese día.
 */
public record ResumenVentasDiaDTO(
        LocalDate fecha,
        Double montoTotal,
        Long cantidadVentas
) {
}
