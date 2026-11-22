package com.vetopia.notificaciones.dto;

import java.util.List;

/** Mensaje listo para enviar: texto plano, HTML alternativo y adjuntos. */
public record MensajeCorreo(String destinatario, String asunto, String html, String texto,
        List<AdjuntoCorreo> adjuntos) {

    /** Copia la lista de adjuntos para conservar la inmutabilidad. */
    public MensajeCorreo {
        adjuntos = adjuntos == null ? List.of() : List.copyOf(adjuntos);
    }
}
