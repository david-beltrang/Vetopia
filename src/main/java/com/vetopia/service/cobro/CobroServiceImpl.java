package com.vetopia.service.cobro;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.dto.cobro.ComprobantePagoDTO;
import com.vetopia.dto.cobro.CobroResumenDTO;
import com.vetopia.dto.cobro.CuentaCobroDTO;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.EstadoCobro;
import com.vetopia.entities.Factura;
import com.vetopia.event.CuentaCobroEnviadaEvent;
import com.vetopia.event.PagoConfirmadoEvent;
import com.vetopia.exception.AccesoDenegadoException;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.exception.ReglaNegocioException;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.service.dueno.DuenoService;
import com.vetopia.service.seguridad.AccesoMascotaService;

/** Implementación del cobro: el backend es la única fuente de verdad del pago. */
@Service
public class CobroServiceImpl implements CobroService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CobroServiceImpl.class);
    private static final String MENSAJE_COMPROBANTE =
            "Pago simulado confirmado. No se realizó ningún cargo real.";

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    private DuenoService duenoService;

    @Autowired
    private AccesoMascotaService accesoMascotaService;

    @Autowired
    private ProveedorPago proveedorPago;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public List<CuentaCobroDTO> listarDelCliente(String correo) {
        Dueno dueno = obtenerDuenoAutenticado(correo);
        return facturaRepository.findByMascotaDuenoIdOrderByFechaEmisionDesc(dueno.getId()).stream()
                .map(this::mapearCuenta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CuentaCobroDTO obtenerDelCliente(Long facturaId, String correo) {
        return mapearCuenta(obtenerFacturaDelCliente(facturaId, correo));
    }

    @Override
    @Transactional
    public ComprobantePagoDTO pagarSimulado(Long facturaId, String correo) {
        Factura factura = obtenerFacturaDelCliente(facturaId, correo);
        if (factura.getEstadoCobro() == EstadoCobro.PAGADA) {
            return construirComprobante(factura, "Este pago ya fue confirmado anteriormente.");
        }
        if (factura.getTotal() == null || factura.getTotal() <= 0) {
            throw new ReglaNegocioException("Esta factura no tiene cargo pendiente de pago.");
        }

        String referencia = proveedorPago.generarReferencia(factura.getId(), factura.getTotal());
        LocalDateTime fechaPago = LocalDateTime.now();
        int actualizadas = facturaRepository.marcarPagada(
                facturaId, EstadoCobro.PAGADA, fechaPago, referencia, factura.getTotal());
        if (actualizadas == 0) {
            // Otra transacción ganó el doble clic: devolvemos su comprobante.
            Factura confirmada = facturaRepository.findById(facturaId).orElseThrow();
            return construirComprobante(confirmada, "Este pago ya fue confirmado anteriormente.");
        }

        factura.setEstadoCobro(EstadoCobro.PAGADA);
        factura.setFechaPago(fechaPago);
        factura.setReferenciaPago(referencia);
        factura.setValorPagado(factura.getTotal());

        LOGGER.info("Pago simulado confirmado factura={} referencia={}", factura.getId(), referencia);
        eventPublisher.publishEvent(new PagoConfirmadoEvent(factura.getId(), referencia));
        return construirComprobante(factura, MENSAJE_COMPROBANTE);
    }

    @Override
    @Transactional(readOnly = true)
    public ComprobantePagoDTO obtenerComprobante(Long facturaId, String correo) {
        Factura factura = obtenerFacturaDelCliente(facturaId, correo);
        if (factura.getEstadoCobro() != EstadoCobro.PAGADA) {
            throw new ReglaNegocioException("La factura todavía no tiene un pago confirmado.");
        }
        return construirComprobante(factura, MENSAJE_COMPROBANTE);
    }

    @Override
    @Transactional
    public void registrarEnvio(Long facturaId) {
        Factura factura = facturaRepository.findById(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la factura con identificador " + facturaId + "."));
        if (factura.getEstadoCobro() == EstadoCobro.PAGADA) {
            return;
        }
        factura.setEstadoCobro(EstadoCobro.ENVIADA);
        factura.setFechaEnvioCuenta(LocalDateTime.now());
        factura.setIntentosEnvio(factura.getIntentosEnvio() + 1);
        facturaRepository.save(factura);
    }

    @Override
    public void reenviarCuenta(Long facturaId) {
        facturaRepository.findById(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la factura con identificador " + facturaId + "."));
        eventPublisher.publishEvent(new CuentaCobroEnviadaEvent(facturaId));
    }

    @Override
    @Transactional(readOnly = true)
    public CobroResumenDTO obtenerResumen() {
        return new CobroResumenDTO(
                facturaRepository.countByEstadoCobro(EstadoCobro.PENDIENTE),
                facturaRepository.countByEstadoCobro(EstadoCobro.ENVIADA),
                facturaRepository.countByEstadoCobro(EstadoCobro.PAGADA),
                facturaRepository.sumTotalByEstadoCobro(EstadoCobro.PENDIENTE));
    }

    /** Resuelve el dueño del JWT actual o falla con 403. */
    private Dueno obtenerDuenoAutenticado(String correo) {
        try {
            Dueno dueno = duenoService.obtenerPorCorreo(correo);
            if (dueno == null) {
                throw new AccesoDenegadoException("No se pudo verificar el cliente autenticado.");
            }
            return dueno;
        } catch (RecursoNoEncontradoException ex) {
            throw new AccesoDenegadoException("No se pudo verificar el cliente autenticado.", ex);
        }
    }

    /** Carga la factura y valida que pertenezca al cliente autenticado. */
    private Factura obtenerFacturaDelCliente(Long facturaId, String correo) {
        Factura factura = facturaRepository.findConDetallePorId(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la factura con identificador " + facturaId + "."));
        accesoMascotaService.verificarAcceso(factura.getMascota().getId(), "cuentas de cobro");
        Dueno dueno = obtenerDuenoAutenticado(correo);
        if (factura.getMascota().getDueno() == null
                || !factura.getMascota().getDueno().getId().equals(dueno.getId())) {
            throw new AccesoDenegadoException("La factura no pertenece al cliente autenticado.");
        }
        return factura;
    }

    private CuentaCobroDTO mapearCuenta(Factura factura) {
        var mascota = factura.getMascota();
        var dueno = mascota.getDueno();
        boolean puedePagar = factura.getEstadoCobro() != EstadoCobro.PAGADA
                && factura.getTotal() != null && factura.getTotal() > 0;
        return new CuentaCobroDTO(
                factura.getId(),
                mascota.getId(),
                mascota.getNombre(),
                dueno == null ? null : dueno.getNombre(),
                dueno == null ? null : dueno.getCorreo(),
                factura.getFechaEmision(),
                factura.getTotal(),
                factura.getEstadoCobro(),
                puedePagar,
                factura.getReferenciaPago(),
                factura.getFechaPago());
    }

    private ComprobantePagoDTO construirComprobante(Factura factura, String mensaje) {
        String referencia = factura.getReferenciaPago() == null
                ? "SIM-" + factura.getId() : factura.getReferenciaPago();
        return new ComprobantePagoDTO(
                referencia,
                factura.getId(),
                factura.getTotal(),
                factura.getFechaPago(),
                mensaje);
    }
}
