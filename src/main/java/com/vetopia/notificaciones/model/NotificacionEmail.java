package com.vetopia.notificaciones.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Trazabilidad de los correos enviados. Guarda {@code mascotaId} como dato plano,
 * sin Foreign Key: el registro debe sobrevivir al borrado en cascada de dueños y
 * mascotas (AC19). En el diagrama entidad-relación es una "referencia lógica".
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "notificaciones_email", indexes = {
        @Index(name = "idx_notificacion_estado", columnList = "estado"),
        @Index(name = "idx_notificacion_mascota_tipo_fecha", columnList = "mascota_id, tipo, fecha_creacion")
})
public class NotificacionEmail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoNotificacion tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoNotificacion estado;

    /** Puede ser nulo cuando el estado es OMITIDO por falta de correo válido. */
    @Column(length = 254)
    private String destinatario;

    @Column(nullable = false, length = 200)
    private String asunto;

    /** Referencia lógica a la mascota; no es una Foreign Key. */
    @Column(name = "mascota_id", nullable = false)
    private Long mascotaId;

    @Column(name = "mascota_nombre", nullable = false, length = 100)
    private String mascotaNombre;

    /** Id del tratamiento o de la factura que originó la notificación. */
    @Column(name = "referencia_id")
    private Long referenciaId;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_envio")
    private LocalDateTime fechaEnvio;

    @Builder.Default
    @Column(nullable = false)
    private int intentos = 0;

    @Column(name = "mensaje_error", length = 500)
    private String mensajeError;
}
