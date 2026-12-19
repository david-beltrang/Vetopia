package com.vetopia.service.cobro;

/** Contrato del proveedor de pagos. Hoy solo existe la implementación simulada. */
public interface ProveedorPago {

    /** Genera una referencia única para intentar cobrar una factura. */
    String generarReferencia(Long facturaId, long total);

    /** Nombre visible del proveedor, usado en comprobantes y correos. */
    String getNombre();
}
