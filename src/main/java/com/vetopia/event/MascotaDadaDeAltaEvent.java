package com.vetopia.event;

/**
 * Evento publicado cuando una mascota es dada de alta y se emite su factura.
 * La fase 3 (correo) podrá suscribirse sin acoplarse al servicio de facturación.
 *
 * @param mascotaId identificador de la mascota dada de alta
 * @param facturaId identificador de la factura emitida
 */
public record MascotaDadaDeAltaEvent(Long mascotaId, Long facturaId) {
}
