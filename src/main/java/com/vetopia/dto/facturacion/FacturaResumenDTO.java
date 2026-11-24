package com.vetopia.dto.facturacion;

import java.time.LocalDate;

import com.vetopia.entities.EstadoCobro;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Resumen de una factura para listados. */
@Getter
@AllArgsConstructor
public class FacturaResumenDTO {

    /** Identificador de la factura. */
    private final Long id;
    /** Fecha en que se emitió. */
    private final LocalDate fechaEmision;
    /** Días facturados de estadía. */
    private final int diasEstadia;
    /** Total facturado en COP. */
    private final Long total;
    /** Estado del cobro hacia el cliente. */
    private final EstadoCobro estadoCobro;
}
