package com.vetopia.service.facturacion;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.dto.facturacion.CuentaDTO;
import com.vetopia.dto.facturacion.FacturaDTO;
import com.vetopia.dto.facturacion.FacturaResumenDTO;
import com.vetopia.dto.facturacion.TratamientoFacturableDTO;
import com.vetopia.entities.Dueno;
import com.vetopia.entities.Factura;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.entities.mascota.dominio_attr.DominioEstado;
import com.vetopia.event.MascotaDadaDeAltaEvent;
import com.vetopia.exception.AccesoDenegadoException;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.exception.ReglaNegocioException;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.service.dueno.DuenoService;
import com.vetopia.service.mascota.MascotaService;

/** Implementación del cálculo, emisión y consulta de facturas. */
@Service
public class FacturacionServiceImpl implements FacturacionService {

    private static final String ROL_ADMIN = "ADMIN";
    private static final String ROL_VETERINARIO = "VETERINARIO";
    private static final String ROL_DUENO = "DUENO";
    private static final int DIAS_MINIMOS = 1;

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private DuenoService duenoService;

    @Autowired
    private ConfiguracionService configuracionService;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public CuentaDTO calcularCuentaParcial(Long mascotaId) {
        Mascota mascota = mascotaService.obtenerMascotaPorId(mascotaId);
        List<Tratamiento> tratamientos = tratamientoRepository.findNoFacturadosPorMascota(mascotaId);
        return calcularCuenta(mascota, LocalDate.now(), configuracionService.obtenerTarifaDiaria(), tratamientos);
    }

    @Override
    @Transactional
    public Factura darDeAltaYFacturar(Long mascotaId) {
        Mascota mascota = mascotaService.obtenerMascotaPorId(mascotaId);
        if (mascota.getEstado() != DominioEstado.ACTIVO) {
            throw new ReglaNegocioException("Solo se puede dar de alta una mascota activa.");
        }

        LocalDate hoy = LocalDate.now();
        List<Tratamiento> tratamientos = tratamientoRepository.findNoFacturadosPorMascota(mascotaId);
        CuentaDTO cuenta = calcularCuenta(mascota, hoy, configuracionService.obtenerTarifaDiaria(), tratamientos);

        mascota.setFechaAlta(hoy);
        mascota.setEstado(DominioEstado.INACTIVO);
        mascotaRepository.save(mascota);

        Factura factura = facturaRepository.saveAndFlush(crearFactura(cuenta, mascota));
        for (Tratamiento tratamiento : tratamientos) {
            tratamiento.setFactura(factura);
        }
        tratamientoRepository.saveAll(tratamientos);
        tratamientoRepository.flush();

        eventPublisher.publishEvent(new MascotaDadaDeAltaEvent(mascota.getId(), factura.getId()));
        return factura;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacturaResumenDTO> listarFacturasDeMascota(Long mascotaId) {
        mascotaService.obtenerMascotaPorId(mascotaId);
        verificarAccesoFacturas(mascotaId);
        return facturaRepository.findByMascotaIdOrderByFechaEmisionDesc(mascotaId).stream()
                .map(factura -> new FacturaResumenDTO(
                        factura.getId(),
                        factura.getFechaEmision(),
                        factura.getDiasEstadia(),
                        factura.getTotal()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FacturaDTO obtenerFactura(Long facturaId) {
        Factura factura = facturaRepository.findConDetallePorId(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la factura con identificador " + facturaId + "."));
        verificarAccesoFacturas(factura.getMascota().getId());
        return mapearFactura(factura, tratamientoRepository.findByFacturaIdOrderByFechaAsc(facturaId));
    }

    /** Cálculo compartido por la cuenta parcial y por el alta facturada. */
    private CuentaDTO calcularCuenta(Mascota mascota, LocalDate fechaAlta, Long tarifaDiaria,
            List<Tratamiento> tratamientos) {
        if (mascota.getFechaIngreso() == null) {
            throw new ReglaNegocioException("La mascota no tiene fecha de ingreso registrada.");
        }
        long diasTranscurridos = ChronoUnit.DAYS.between(mascota.getFechaIngreso(), fechaAlta);
        int diasEstadia = (int) Math.max(DIAS_MINIMOS, diasTranscurridos);
        long subtotalEstadia = diasEstadia * tarifaDiaria;
        long subtotalTratamientos = tratamientos.stream()
                .mapToLong(tratamiento -> tratamiento.getPrecioUnitario() == null ? 0L : tratamiento.getPrecioUnitario())
                .sum();

        return new CuentaDTO(
                mascota.getId(),
                mascota.getFechaIngreso(),
                fechaAlta,
                diasEstadia,
                tarifaDiaria,
                subtotalEstadia,
                subtotalTratamientos,
                subtotalEstadia + subtotalTratamientos,
                tratamientos.stream().map(this::mapearTratamiento).toList());
    }

    /** Copia los importes calculados para que los cambios futuros no alteren la factura. */
    private Factura crearFactura(CuentaDTO cuenta, Mascota mascota) {
        return Factura.builder()
                .mascota(mascota)
                .fechaEmision(cuenta.getFechaAlta())
                .diasEstadia(cuenta.getDiasEstadia())
                .tarifaDiaria(cuenta.getTarifaDiaria())
                .subtotalEstadia(cuenta.getSubtotalEstadia())
                .subtotalTratamientos(cuenta.getSubtotalTratamientos())
                .total(cuenta.getTotal())
                .build();
    }

    /** Convierte la factura y sus tratamientos a DTO, sin filtrar entidades JPA. */
    private FacturaDTO mapearFactura(Factura factura, List<Tratamiento> tratamientos) {
        Mascota mascota = factura.getMascota();
        Dueno dueno = mascota.getDueno();
        return new FacturaDTO(
                factura.getId(),
                mascota.getId(),
                mascota.getNombre(),
                dueno == null ? null : dueno.getNombre(),
                dueno == null ? null : dueno.getCorreo(),
                mascota.getFechaIngreso(),
                mascota.getFechaAlta(),
                factura.getFechaEmision(),
                factura.getDiasEstadia(),
                factura.getTarifaDiaria(),
                factura.getSubtotalEstadia(),
                factura.getSubtotalTratamientos(),
                factura.getTotal(),
                tratamientos.stream().map(this::mapearTratamiento).toList());
    }

    /** Proyecta un tratamiento al detalle mostrado en cuenta, factura y PDF. */
    private TratamientoFacturableDTO mapearTratamiento(Tratamiento tratamiento) {
        String medicamento = tratamiento.getDroga() == null ? null : tratamiento.getDroga().getNombre();
        String veterinario = tratamiento.getVeterinario() == null ? null : tratamiento.getVeterinario().getNombre();
        Long precio = tratamiento.getPrecioUnitario() == null ? 0L : tratamiento.getPrecioUnitario();
        return new TratamientoFacturableDTO(
                tratamiento.getFecha(), medicamento, veterinario, precio);
    }

    /** El personal ve todas las facturas; un cliente solo ve las de sus mascotas. */
    private void verificarAccesoFacturas(Long mascotaId) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new AccesoDenegadoException("Debe iniciar sesión para consultar facturas.");
        }

        boolean personal = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(rol -> ROL_ADMIN.equals(rol) || ROL_VETERINARIO.equals(rol));
        if (personal) {
            return;
        }

        boolean cliente = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(ROL_DUENO::equals);
        if (!cliente) {
            throw new AccesoDenegadoException("No tiene permiso para consultar estas facturas.");
        }

        Dueno dueno;
        try {
            dueno = duenoService.obtenerPorCorreo(autenticacion.getName());
        } catch (RecursoNoEncontradoException ex) {
            throw new AccesoDenegadoException("No se pudo verificar la propiedad de la mascota.", ex);
        }
        Mascota mascota = mascotaService.obtenerMascotaPorId(mascotaId);
        if (dueno == null || mascota.getDueno() == null
                || !mascota.getDueno().getId().equals(dueno.getId())) {
            throw new AccesoDenegadoException("La mascota no pertenece al cliente autenticado.");
        }
    }
}
