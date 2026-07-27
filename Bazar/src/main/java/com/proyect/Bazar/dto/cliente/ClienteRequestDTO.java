package com.proyect.Bazar.dto.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteRequestDTO(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 100, message = "El apellido no puede superar los 100 caracteres")
        String apellido,

        /*
         * String y no Long: un DNI no es un número con el que se opere,
         * es un identificador. Como Long perdería ceros a la izquierda
         * y habilitaría restas y sumas que no tienen sentido.
         */
        @NotBlank(message = "El DNI es obligatorio")
        @Pattern(regexp = "\\d{7,8}", message = "El DNI debe tener entre 7 y 8 dígitos, sin puntos ni letras")
        String dni
) {
}
