package com.proyect.Bazar.exception;

/**
 * Se lanza cuando se pide por id un recurso que no existe.
 * Extiende RuntimeException (unchecked) a propósito: si fuera checked,
 * todas las firmas de service y controller se llenarían de `throws`.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String mensaje) {
        super(mensaje);
    }

    /**
     * Atajo para el caso más común: "Producto con id 7 no encontrado".
     */
    public ResourceNotFoundException(String recurso, Object id) {
        super("%s con id %s no encontrado".formatted(recurso, id));
    }
}
