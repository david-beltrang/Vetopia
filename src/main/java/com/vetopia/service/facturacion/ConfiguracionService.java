package com.vetopia.service.facturacion;

/** Reglas de negocio de la configuración global de facturación. */
public interface ConfiguracionService {

    /** Devuelve la tarifa diaria vigente en COP. */
    Long obtenerTarifaDiaria();

    /** Actualiza la tarifa diaria de la clínica. */
    void actualizarTarifaDiaria(Long nuevaTarifa);
}
