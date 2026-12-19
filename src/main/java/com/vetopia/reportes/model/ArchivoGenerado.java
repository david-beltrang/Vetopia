package com.vetopia.reportes.model;

/** Bytes listos para descargar, con nombre seguro y tipo MIME. */
public record ArchivoGenerado(String nombre, String contentType, byte[] contenido) {

    public ArchivoGenerado {
        if (nombre == null || nombre.isBlank() || contenido == null) {
            throw new IllegalArgumentException("El archivo generado necesita nombre y contenido.");
        }
    }
}
