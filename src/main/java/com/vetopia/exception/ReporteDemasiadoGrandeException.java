package com.vetopia.exception;

/** Se lanza cuando un reporte supera el límite configurado de filas (422). */
public class ReporteDemasiadoGrandeException extends RuntimeException {

    public ReporteDemasiadoGrandeException() {
        super("El reporte supera el máximo de filas; reduce el rango");
    }
}
