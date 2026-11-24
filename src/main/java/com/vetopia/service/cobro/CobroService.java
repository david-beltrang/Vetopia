package com.vetopia.service.cobro;

import java.util.List;

import com.vetopia.dto.cobro.ComprobantePagoDTO;
import com.vetopia.dto.cobro.CobroResumenDTO;
import com.vetopia.dto.cobro.CuentaCobroDTO;
import com.vetopia.exception.AccesoDenegadoException;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.exception.ReglaNegocioException;

/** Reglas de la cuenta de cobro y del pago simulado del cliente. */
public interface CobroService {

    /** Lista las cuentas de cobro de las mascotas del cliente autenticado. */
    List<CuentaCobroDTO> listarDelCliente(String correo);

    /** Devuelve una cuenta validando que la mascota pertenezca al cliente. */
    CuentaCobroDTO obtenerDelCliente(Long facturaId, String correo);

    /** Confirma un pago simulado; repetir la llamada devuelve el mismo comprobante. */
    ComprobantePagoDTO pagarSimulado(Long facturaId, String correo)
            throws AccesoDenegadoException, RecursoNoEncontradoException, ReglaNegocioException;

    /** Devuelve el comprobante de una factura ya pagada sin modificar su estado. */
    ComprobantePagoDTO obtenerComprobante(Long facturaId, String correo);

    /** Registra que la cuenta fue enviada correctamente. */
    void registrarEnvio(Long facturaId);

    /** Publica el evento que solicita enviar o reenviar la cuenta por correo. */
    void reenviarCuenta(Long facturaId);

    /** Indicadores de cobros para el panel administrativo. */
    CobroResumenDTO obtenerResumen();
}
