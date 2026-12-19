package com.vetopia.dto.cobro;

import java.time.LocalDateTime;

/** Comprobante del pago simulado confirmado por el backend. */
public record ComprobantePagoDTO(
        String referenciaPago,
        Long facturaId,
        Long total,
        LocalDateTime fechaPago,
        String mensaje) {
}
