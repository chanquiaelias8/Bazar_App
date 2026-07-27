package com.proyect.Bazar.exception;

/**
 * Regla de negocio violada: la petición está bien formada y el recurso existe,
 * pero la operación no es válida en el estado actual del sistema.
 * Se mapea a 409 CONFLICT en GlobalExceptionHandler.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String mensaje) {
        super(mensaje);
    }
}
