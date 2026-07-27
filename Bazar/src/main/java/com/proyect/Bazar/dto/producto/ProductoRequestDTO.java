package com.proyect.Bazar.dto.producto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para crear/editar un producto.
 * No incluye codigoProducto: el id lo genera la base (POST) o viene en la URL (PUT).
 * Así el cliente no puede intentar setear el id a mano.
 */
public record ProductoRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "La marca es obligatoria")
        @Size(max = 100, message = "La marca no puede superar los 100 caracteres")
        String marca,

        @NotNull(message = "El costo es obligatorio")
        @DecimalMin(value = "0.0", inclusive = false, message = "El costo debe ser mayor a 0")
        Double costo,

        @NotNull(message = "La cantidad disponible es obligatoria")
        @DecimalMin(value = "0.0", message = "La cantidad disponible no puede ser negativa")
        Double cantidadDisponible
) {
}
