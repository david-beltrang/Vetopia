package com.vetopia.notificaciones.dto;

import java.time.LocalDateTime;

import com.vetopia.notificaciones.model.EstadoNotificacion;
import com.vetopia.notificaciones.model.TipoNotificacion;

/** Representación REST de la bitácora de correos, sin exponer la entidad. */
public record NotificacionDTO(
        Long id,
        TipoNotificacion tipo,
        EstadoNotificacion estado,
        String destinatario,
        String asunto,
        Long mascotaId,
        String mascotaNombre,
        Long referenciaId,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaEnvio,
        int intentos,
        String mensajeError) {
}
