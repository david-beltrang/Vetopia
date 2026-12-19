package com.vetopia.reportes.model;

/** Encabezado y tipo de una columna del modelo neutral de reportes. */
public record ColumnaReporte(String encabezado, TipoColumna tipo) {

    public ColumnaReporte {
        if (encabezado == null || encabezado.isBlank()) {
            throw new IllegalArgumentException("El encabezado de la columna es obligatorio.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de la columna es obligatorio.");
        }
    }
}
