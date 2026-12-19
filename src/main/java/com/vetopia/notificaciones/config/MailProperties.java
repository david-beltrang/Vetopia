package com.vetopia.notificaciones.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades del envío de correo. Se enlazan desde el prefijo {@code app.mail}
 * para mantener fuera del código los valores SMTP y la política de reintentos.
 */
@ConfigurationProperties(prefix = "app.mail")
public record MailProperties(
        boolean enabled,
        String remitente,
        String nombreRemitente,
        int maxIntentos,
        long reintentoCadaMs) {
}
