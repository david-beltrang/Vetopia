package com.vetopia.event;

/**
 * Solicitud para enviar (o reenviar) la cuenta de cobro de una factura.
 * El listener de correo se encarga de registrar el resultado.
 */
public record CuentaCobroEnviadaEvent(Long facturaId) {
}
