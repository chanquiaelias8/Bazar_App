package com.proyect.Bazar.dto.venta;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO de entrada de una venta.
 *
 * Ojo con lo que NO está acá: `total`. No se recibe, se calcula en el service
 * sumando costo × cantidad de cada línea. Si lo recibieras del cliente,
 * cualquiera podría mandar una venta de $1 con productos de $50.000: el total
 * es un dato derivado, y los datos derivados no se aceptan desde afuera.
 *
 * Y del cliente/productos se reciben sólo los IDs, no objetos anidados:
 * el POST /ventas referencia entidades que ya existen, no las crea.
 */
public record VentaRequestDTO(

        @NotNull(message = "La fecha de la venta es obligatoria")
        @PastOrPresent(message = "La fecha de la venta no puede ser futura")
        LocalDate fechaVenta,

        @NotNull(message = "El id del cliente es obligatorio")
        Long idCliente,

        /*
         * @Valid en el elemento, no sólo en la lista: sin eso las validaciones
         * de ItemVentaRequestDTO (cantidad > 0) no se ejecutan y una cantidad
         * negativa llegaría al service.
         */
        @NotEmpty(message = "La venta debe tener al menos un producto")
        List<@NotNull(message = "El item no puede ser nulo") @Valid ItemVentaRequestDTO> items
) {
}
