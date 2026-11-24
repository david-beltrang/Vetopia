package com.vetopia.dto.cobro;

/** Indicadores de cobros mostrados en el panel administrativo. */
public record CobroResumenDTO(
        long pendientes,
        long enviadas,
        long pagadas,
        long totalPendiente) {
}
