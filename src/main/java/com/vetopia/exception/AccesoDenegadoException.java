package com.vetopia.exception;

/** Se lanza cuando un usuario autenticado intenta consultar recursos ajenos. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String message) {
        super(message);
    }

    public AccesoDenegadoException(String message, Throwable cause) {
        super(message, cause);
    }
}
