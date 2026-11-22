package com.vetopia.notificaciones.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Datos públicos de la clínica usados en correos y encabezados de reportes. */
@ConfigurationProperties(prefix = "app.clinica")
public record ClinicaProperties(String nombre, String telefono, String direccion) {
}
