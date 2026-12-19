package com.vetopia.dto.facturacion;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Cuenta parcial de una hospitalización; no se persiste en la base de datos. */
@Getter
@AllArgsConstructor
public class CuentaDTO {

    /** Identificador de la mascota. */
    private final Long mascotaId;
    /** Fecha en que inició la hospitalización. */
    private final LocalDate fechaIngreso;
    /** Fecha de alta usada en el cálculo (hoy en la cuenta parcial). */
    private final LocalDate fechaAlta;
    /** Días de estadía, con mínimo de uno. */
    private final int diasEstadia;
    /** Tarifa diaria vigente al calcular. */
    private final Long tarifaDiaria;
    /** Subtotal de la estadía en COP. */
    private final Long subtotalEstadia;
    /** Subtotal de tratamientos no facturados en COP. */
    private final Long subtotalTratamientos;
    /** Total de la cuenta en COP. */
    private final Long total;
    /** Detalle de los tratamientos no facturados. */
    private final List<TratamientoFacturableDTO> tratamientos;
}
