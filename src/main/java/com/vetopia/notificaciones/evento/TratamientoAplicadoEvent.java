package com.vetopia.notificaciones.evento;

/** Evento publicado después de aplicar un tratamiento a una mascota. */
public record TratamientoAplicadoEvent(Long tratamientoId, Long mascotaId) {
}
