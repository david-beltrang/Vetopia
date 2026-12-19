package com.vetopia.notificaciones.dto;

import java.time.LocalDate;
import java.util.List;

import com.vetopia.notificaciones.model.TipoNotificacion;

/**
 * Datos inmutables que necesitan las plantillas de correo. Se construye en otro
 * bean transaccional para que el listener asíncrono no manipule entidades JPA.
 *
 * @param nombreDueno      nombre del destinatario
 * @param correoDueno      correo del destinatario (puede ser inválido o nulo)
 * @param mascotaId        identificador de la mascota (referencia lógica)
 * @param nombreMascota    nombre de la mascota
 * @param especie          especie en texto legible
 * @param raza             raza de la mascota
 * @param edadDescripcion  edad en formato humano
 * @param pesoKg           peso en kilogramos
 * @param enfermedad       diagnóstico o "En evaluación"
 * @param fechaIngreso     fecha de ingreso a hospitalización
 * @param tratamientos     tratamientos aplicados el día del evento
 * @param tipo             tipo de notificación que se está preparando
 * @param facturaId        factura asociada al alta (solo MASCOTA_ALTA)
 * @param diasEstadia      días facturados (solo MASCOTA_ALTA)
 * @param total            total facturado en COP (solo MASCOTA_ALTA)
 * @param frontendUrl      base del portal del cliente
 * @param clinica          datos públicos de la clínica
 */
public record ContextoCorreo(
        String nombreDueno,
        String correoDueno,
        Long mascotaId,
        String nombreMascota,
        String especie,
        String raza,
        String edadDescripcion,
        Double pesoKg,
        String enfermedad,
        LocalDate fechaIngreso,
        List<TratamientoCorreo> tratamientos,
        TipoNotificacion tipo,
        Long facturaId,
        Integer diasEstadia,
        Long total,
        String frontendUrl,
        DatosClinicaCorreo clinica) {

    /** Copia la lista para conservar la inmutabilidad del record. */
    public ContextoCorreo {
        tratamientos = tratamientos == null ? List.of() : List.copyOf(tratamientos);
    }

    /** Texto del botón que lleva al portal del cliente. */
    public String etiquetaPortal() {
        return "Ver el estado de " + nombreMascota;
    }

    /** Ruta real del portal del cliente en esta aplicación Angular. */
    public String urlPortal() {
        String base = frontendUrl == null ? "" : frontendUrl.replaceAll("/+$", "");
        return base + "/cliente/mascotas";
    }
}
