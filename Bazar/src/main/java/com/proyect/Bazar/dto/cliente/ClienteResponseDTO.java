package com.proyect.Bazar.dto.cliente;

public record ClienteResponseDTO(
        Long idCliente,
        String nombre,
        String apellido,
        String dni
) {
}
