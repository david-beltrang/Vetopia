package com.vetopia.service.facturacion;

import java.util.List;

import com.vetopia.dto.facturacion.CuentaDTO;
import com.vetopia.dto.facturacion.FacturaDTO;
import com.vetopia.dto.facturacion.FacturaResumenDTO;
import com.vetopia.entities.Factura;

/** Reglas de negocio de la facturación de hospitalizaciones. */
public interface FacturacionService {

    /** Calcula la cuenta en tiempo real sin persistir cambios. */
    CuentaDTO calcularCuentaParcial(Long mascotaId);

    /** Da de alta una mascota activa y emite su factura de forma transaccional. */
    Factura darDeAltaYFacturar(Long mascotaId);

    /** Lista las facturas de una mascota validando el acceso del solicitante. */
    List<FacturaResumenDTO> listarFacturasDeMascota(Long mascotaId);

    /** Devuelve el detalle de una factura validando el acceso del solicitante. */
    FacturaDTO obtenerFactura(Long facturaId);

    /**
     * Devuelve el detalle de una factura sin validar el contexto de seguridad.
     * Lo usan procesos internos, como el listener de correo que corre sin
     * autenticación en otro hilo; nunca debe llamarse desde un controlador.
     */
    FacturaDTO obtenerFacturaInterna(Long facturaId);
}
