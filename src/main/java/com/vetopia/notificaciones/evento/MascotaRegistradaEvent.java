package com.vetopia.notificaciones.evento;

/**
 * Evento publicado después de registrar una mascota. Solo transporta el id para
 * que el listener asíncrono pueda cargar los datos en su propia transacción.
 */
public record MascotaRegistradaEvent(Long mascotaId) {
}
