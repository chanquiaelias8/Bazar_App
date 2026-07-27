package com.proyect.Bazar.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Cuerpo uniforme para todas las respuestas de error de la API.
 * `errores` sólo aparece en el JSON cuando hay errores de validación por campo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String path,
        Map<String, String> errores
) {
    public static ApiError of(int status, String error, String mensaje, String path) {
        return new ApiError(LocalDateTime.now(), status, error, mensaje, path, null);
    }

    public static ApiError deValidacion(int status, String error, String mensaje,
                                        String path, Map<String, String> errores) {
        return new ApiError(LocalDateTime.now(), status, error, mensaje, path, errores);
    }
}
