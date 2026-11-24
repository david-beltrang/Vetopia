package com.vetopia.dto.facturacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.vetopia.entities.EstadoCobro;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Detalle completo de una factura, sin exponer entidades JPA. */
@Getter
@AllArgsConstructor
public class FacturaDTO {

    /** Identificador de la factura. */
    private final Long id;
    /** Identificador de la mascota facturada. */
    private final Long mascotaId;
    /** Nombre de la mascota. */
    private final String mascotaNombre;
    /** Nombre del dueño de la mascota. */
    private final String duenoNombre;
    /** Correo del dueño de la mascota. */
    private final String duenoCorreo;
    /** Inicio de la hospitalización facturada. */
    private final LocalDate fechaIngreso;
    /** Fecha de alta de la hospitalización. */
    private final LocalDate fechaAlta;
    /** Fecha de emisión de la factura. */
    private final LocalDate fechaEmision;
    /** Días de estadía facturados. */
    private final int diasEstadia;
    /** Tarifa diaria copiada al emitir. */
    private final Long tarifaDiaria;
    /** Subtotal de estadía en COP. */
    private final Long subtotalEstadia;
    /** Subtotal de tratamientos en COP. */
    private final Long subtotalTratamientos;
    /** Total facturado en COP. */
    private final Long total;
    /** Tratamientos cobrados en esta factura. */
    private final List<TratamientoFacturableDTO> tratamientos;
    /** Estado del cobro hacia el cliente. */
    private final EstadoCobro estadoCobro;
    /** Referencia del pago simulado, cuando ya fue confirmado. */
    private final String referenciaPago;
    /** Fecha de confirmación del pago simulado. */
    private final LocalDateTime fechaPago;
}
