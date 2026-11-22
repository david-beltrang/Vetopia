package com.vetopia.notificaciones.model;

/** Resultado del intento de envío de una notificación. */
public enum EstadoNotificacion {
    PENDIENTE,
    ENVIADO,
    FALLIDO,
    /** No se envió a propósito, por ejemplo porque el dueño no tiene correo válido. */
    OMITIDO
}
