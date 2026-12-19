package com.vetopia.dto.cobro;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.vetopia.entities.EstadoCobro;

/**
 * Cuenta de cobro que ve el cliente. Reutiliza los importes de la factura;
 * no es una segunda entidad contable.
 */
public record CuentaCobroDTO(
        Long facturaId,
        Long mascotaId,
        String mascotaNombre,
        String duenoNombre,
        String duenoCorreo,
        LocalDate fechaEmision,
        Long total,
        EstadoCobro estadoCobro,
        boolean puedePagar,
        String referenciaPago,
        LocalDateTime fechaPago) {
}
