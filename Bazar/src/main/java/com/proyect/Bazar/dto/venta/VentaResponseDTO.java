package com.proyect.Bazar.dto.venta;

import com.proyect.Bazar.dto.cliente.ClienteResponseDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * Salida asimétrica respecto de la entrada: el request recibe IDs y cantidades,
 * la respuesta devuelve los objetos completos ya resueltos, para que
 * el front no tenga que hacer una request por cada producto.
 *
 * `items` reemplaza a la vieja lista `productos`: antes cada producto aparecía
 * una sola vez y no había cantidad, así que la lista alcanzaba. Ahora cada
 * línea lleva su cantidad y su subtotal.
 */
public record VentaResponseDTO(
        Long codigoVenta,
        LocalDate fechaVenta,
        Double total,
        ClienteResponseDTO cliente,
        List<ItemVentaResponseDTO> items
) {
}
