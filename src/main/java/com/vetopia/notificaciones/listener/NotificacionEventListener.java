package com.vetopia.notificaciones.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.vetopia.event.MascotaDadaDeAltaEvent;
import com.vetopia.notificaciones.config.MailProperties;
import com.vetopia.notificaciones.evento.MascotaRegistradaEvent;
import com.vetopia.notificaciones.evento.TratamientoAplicadoEvent;
import com.vetopia.notificaciones.service.NotificacionService;

/**
 * Observer de los eventos de negocio. Escucha solo después del commit y en un
 * hilo propio, de modo que un fallo del SMTP nunca revierta una operación ni
 * demore la respuesta HTTP.
 */
@Component
public class NotificacionEventListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificacionEventListener.class);

    @Autowired
    private NotificacionService notificacionService;

    @Autowired
    private MailProperties mailProperties;

    /** Correo de ingreso de una mascota. */
    @Async("emailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alRegistrarMascota(MascotaRegistradaEvent evento) {
        ejecutarSinPropagarErrores(
                () -> notificacionService.notificarMascotaRegistrada(evento.mascotaId()));
    }

    /** Correo diario de tratamientos aplicados. */
    @Async("emailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alAplicarTratamiento(TratamientoAplicadoEvent evento) {
        ejecutarSinPropagarErrores(() -> notificacionService.notificarTratamientoAplicado(
                evento.mascotaId(), evento.tratamientoId()));
    }

    /** Correo de alta con la factura PDF adjunta. */
    @Async("emailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alDarDeAlta(MascotaDadaDeAltaEvent evento) {
        ejecutarSinPropagarErrores(
                () -> notificacionService.notificarAlta(evento.mascotaId(), evento.facturaId()));
    }

    /** Si el correo está desactivado no hace nada; nunca propaga excepciones. */
    private void ejecutarSinPropagarErrores(Runnable accion) {
        if (!mailProperties.enabled()) {
            return;
        }
        try {
            accion.run();
        } catch (Exception ex) {
            LOGGER.error("Error procesando notificación por correo", ex);
        }
    }
}
