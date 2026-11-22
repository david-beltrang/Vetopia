package com.vetopia.dto;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;

/** Solicitud para reservar una cita. Se valida en el controlador antes de llegar al servicio. */
public record CrearCitaDTO(
        @NotNull(message = "Debe indicar el dueño de la cita.")
        Long duenoId,
        @NotEmpty(message = "Debe seleccionar al menos una mascota.")
        List<Long> mascotaIds,
        @NotBlank(message = "Debe indicar el motivo de la cita.")
        String motivo,
        @NotBlank(message = "Debe indicar la especialidad.")
        String especialidad,
        @NotNull(message = "Debe indicar la fecha y hora de la cita.")
        LocalDateTime fechaHoraInicio) {
}
