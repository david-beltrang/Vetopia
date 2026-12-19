package com.vetopia.event;

/**
 * Evento publicado cuando el backend confirma un pago simulado.
 *
 * @param facturaId factura cancelada
 * @param referenciaPago referencia única generada por el proveedor simulado
 */
public record PagoConfirmadoEvent(Long facturaId, String referenciaPago) {
}
