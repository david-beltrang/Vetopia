package com.vetopia.service.cobro;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Proveedor de pagos gratuito: no llama a ningún servicio externo, no guarda
 * credenciales y no mueve dinero. Solo produce una referencia demostrativa.
 */
@Component
public class ProveedorPagoSimulado implements ProveedorPago {

    @Override
    public String generarReferencia(Long facturaId, long total) {
        return "SIM-" + facturaId + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Override
    public String getNombre() {
        return "Pago simulado (sin cargo)";
    }
}
