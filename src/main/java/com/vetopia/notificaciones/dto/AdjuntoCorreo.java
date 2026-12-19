package com.vetopia.notificaciones.dto;

/** Archivo adjunto de un correo, construido en memoria. */
public record AdjuntoCorreo(String nombre, byte[] contenido, String contentType) {

    /** Copia el arreglo para evitar modificaciones accidentales. */
    public AdjuntoCorreo {
        contenido = contenido == null ? new byte[0] : contenido.clone();
    }

    /** Devuelve una copia del contenido. */
    @Override
    public byte[] contenido() {
        return contenido.clone();
    }
}
