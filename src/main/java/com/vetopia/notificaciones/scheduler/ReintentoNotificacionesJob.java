package com.vetopia.notificaciones.scheduler;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.vetopia.notificaciones.config.MailProperties;
import com.vetopia.notificaciones.model.EstadoNotificacion;
import com.vetopia.notificaciones.model.NotificacionEmail;
import com.vetopia.notificaciones.repository.NotificacionEmailRepository;
import com.vetopia.notificaciones.service.NotificacionService;

/** Reintenta fallos recientes con intentos disponibles, sin detener el job por uno malo. */
@Component
public class ReintentoNotificacionesJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(ReintentoNotificacionesJob.class);

    @Autowired
    private NotificacionEmailRepository notificacionRepository;

    @Autowired
    private NotificacionService notificacionService;

    @Autowired
    private MailProperties mailProperties;

    @Autowired
    private Clock relojAplicacion;

    /** Se ejecuta con la frecuencia configurada en {@code app.mail.reintento-cada-ms}. */
    @Scheduled(fixedDelayString = "${app.mail.reintento-cada-ms:600000}")
    public void reintentarFallidos() {
        if (!mailProperties.enabled()) {
            return;
        }
        LocalDateTime limite = LocalDateTime.now(relojAplicacion).minusHours(24);
        List<NotificacionEmail> pendientes = notificacionRepository
                .findByEstadoAndIntentosLessThanAndFechaCreacionAfter(
                        EstadoNotificacion.FALLIDO, mailProperties.maxIntentos(), limite,
                        PageRequest.of(0, 100));
        for (NotificacionEmail notificacion : pendientes) {
            try {
                notificacionService.reintentar(notificacion.getId());
            } catch (Exception ex) {
                LOGGER.warn("No se pudo reintentar la notificación {}", notificacion.getId(), ex);
            }
        }
    }
}
