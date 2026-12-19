package com.vetopia.dto.facturacion;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Detalle de un tratamiento incluido en la cuenta o en una factura. */
@Getter
@AllArgsConstructor
public class TratamientoFacturableDTO {

    /** Fecha en que se aplicó el tratamiento. */
    private final LocalDate fecha;
    /** Nombre del medicamento aplicado. */
    private final String medicamento;
    /** Nombre del veterinario que lo aplicó, cuando existe. */
    private final String veterinario;
    /** Precio congelado al aplicar el tratamiento, en COP. */
    private final Long precioUnitario;
}
