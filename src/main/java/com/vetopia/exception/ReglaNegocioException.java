package com.vetopia.exception;

/**
 * Excepción propia para representar una violación de una regla de negocio.
 * Se traduce en un 409 (Conflicto) en la API REST para que el frontend pueda
 * mostrar al usuario por qué no se pudo completar la operación.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String message) {
        super(message);
    }

    public ReglaNegocioException(String message, Throwable cause) {
        super(message, cause);
    }
}
