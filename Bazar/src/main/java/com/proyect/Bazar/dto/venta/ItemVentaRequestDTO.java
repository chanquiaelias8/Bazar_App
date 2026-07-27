package com.proyect.Bazar.dto.venta;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Una línea del pedido: qué producto y cuántas unidades.
 *
 * Reemplaza a la lista plana de códigos que recibía VentaRequestDTO. Con
 * `codigosProductos` no había forma de pedir tres unidades de lo mismo:
 * repetir el código chocaba contra la PK de la tabla intermedia y devolvía un
 * 409. La cantidad tiene que ser un dato explícito de la línea, no algo
 * inferido de cuántas veces aparece un id en un array.
 */
public record ItemVentaRequestDTO(

        @NotNull(message = "El código de producto es obligatorio")
        Long codigoProducto,

        /*
         * Double para acompañar a cantidadDisponible, que también lo es.
         * El mínimo excluyente descarta 0 y negativos: una línea de cantidad 0
         * no es una venta, es una línea que no debería haberse enviado.
         */
        @NotNull(message = "La cantidad es obligatoria")
        @DecimalMin(value = "0.0", inclusive = false,
                message = "La cantidad debe ser mayor que cero")
        Double cantidad
) {
}
