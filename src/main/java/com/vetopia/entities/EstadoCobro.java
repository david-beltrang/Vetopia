package com.vetopia.entities;

/** Estado del cobro de una factura emitida. */
public enum EstadoCobro {

    /** La factura fue emitida pero todavía no se envió la cuenta al cliente. */
    PENDIENTE,
    /** La cuenta de cobro ya fue enviada al correo del dueño. */
    ENVIADA,
    /** El pago simulado fue confirmado por el backend. */
    PAGADA
}
