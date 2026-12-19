package com.vetopia.reportes.model;

/** Par clave-valor del bloque de resumen de un reporte. */
public record Dato(String etiqueta, Object valor, TipoColumna tipo) {

    public Dato {
        if (etiqueta == null || etiqueta.isBlank()) {
            throw new IllegalArgumentException("La etiqueta del dato es obligatoria.");
        }
    }

    /** Crea un dato de texto. */
    public static Dato texto(String etiqueta, Object valor) {
        return new Dato(etiqueta, valor, TipoColumna.TEXTO);
    }

    /** Crea un dato monetario en pesos colombianos enteros. */
    public static Dato moneda(String etiqueta, Long valor) {
        return new Dato(etiqueta, valor, TipoColumna.MONEDA);
    }

    /** Crea un dato entero. */
    public static Dato entero(String etiqueta, Object valor) {
        return new Dato(etiqueta, valor, TipoColumna.ENTERO);
    }
}
