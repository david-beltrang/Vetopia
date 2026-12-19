package com.vetopia.notificaciones.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.Factura;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.notificaciones.config.ClinicaProperties;
import com.vetopia.notificaciones.dto.ContextoCorreo;
import com.vetopia.notificaciones.dto.DatosClinicaCorreo;
import com.vetopia.notificaciones.dto.TratamientoCorreo;
import com.vetopia.notificaciones.model.TipoNotificacion;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.MascotaRepository;
import com.vetopia.repository.TratamientoRepository;

/**
 * Carga en una transacción de solo lectura toda la información que renderizan
 * las plantillas. Es un bean separado del listener para que el proxy
 * transaccional se aplique al hilo asíncrono.
 */
@Service
public class ContextoCorreoService {

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    private ClinicaProperties clinicaProperties;

    @Autowired
    private Clock relojAplicacion;

    @Value("${app.frontend.url:http://localhost:4200}")
    private String frontendUrl;

    /** Contexto para el correo de ingreso de una mascota. */
    @Transactional(readOnly = true)
    public ContextoCorreo contextoMascotaRegistrada(Long mascotaId) {
        return construir(mascotaRepository.findConDuenoPorId(mascotaId)
                .orElseThrow(() -> mascotaNoEncontrada(mascotaId)),
                List.of(), TipoNotificacion.MASCOTA_REGISTRADA, null);
    }

    /** Contexto con los tratamientos aplicados hoy para el correo diario. */
    @Transactional(readOnly = true)
    public ContextoCorreo contextoTratamientosDelDia(Long mascotaId) {
        LocalDate hoy = LocalDate.now(relojAplicacion);
        List<Tratamiento> tratamientos = tratamientoRepository.findDelDiaPorMascota(mascotaId, hoy);
        return construir(mascotaRepository.findConDuenoPorId(mascotaId)
                .orElseThrow(() -> mascotaNoEncontrada(mascotaId)),
                tratamientos, TipoNotificacion.TRATAMIENTO_APLICADO, null);
    }

    /** Contexto del alta con los importes congelados en la factura. */
    @Transactional(readOnly = true)
    public ContextoCorreo contextoAlta(Long mascotaId, Long facturaId) {
        Mascota mascota = mascotaRepository.findConDuenoPorId(mascotaId)
                .orElseThrow(() -> mascotaNoEncontrada(mascotaId));
        Factura factura = facturaRepository.findById(facturaId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la factura con identificador " + facturaId + "."));
        if (factura.getMascota() == null || !mascotaId.equals(factura.getMascota().getId())) {
            throw new RecursoNoEncontradoException(
                    "La factura no pertenece a la mascota indicada.");
        }
        return construir(mascota, List.of(), TipoNotificacion.MASCOTA_ALTA, factura);
    }

    /** Arma el record inmutable reutilizado por las tres plantillas. */
    private ContextoCorreo construir(Mascota mascota, List<Tratamiento> tratamientos,
            TipoNotificacion tipo, Factura factura) {
        List<TratamientoCorreo> resumen = tratamientos.stream()
                .map(this::mapearTratamiento)
                .toList();
        String especie = mascota.getEspecie() == null ? "No registrada" : mascota.getEspecie().getValor();
        return new ContextoCorreo(
                mascota.getDueno() == null ? "Estimado cliente" : mascota.getDueno().getNombre(),
                mascota.getDueno() == null ? null : mascota.getDueno().getCorreo(),
                mascota.getId(),
                mascota.getNombre(),
                especie,
                mascota.getRaza(),
                mascota.obtenerEdadDescripcion(),
                mascota.getPesoKg(),
                // La entidad Mascota no tiene campo de diagnóstico: se muestra este texto.
                "En evaluación",
                mascota.getFechaIngreso(),
                resumen,
                tipo,
                factura == null ? null : factura.getId(),
                factura == null ? null : factura.getDiasEstadia(),
                factura == null ? null : factura.getTotal(),
                frontendUrl,
                new DatosClinicaCorreo(clinicaProperties.nombre(), clinicaProperties.telefono(),
                        clinicaProperties.direccion()));
    }

    /** Proyecta un tratamiento sin exponer la entidadni su precio interno. */
    private TratamientoCorreo mapearTratamiento(Tratamiento tratamiento) {
        String medicamento = tratamiento.getDroga() == null
                ? "Medicamento no registrado" : tratamiento.getDroga().getNombre();
        String veterinario = tratamiento.getVeterinario() == null
                ? "Personal veterinario" : tratamiento.getVeterinario().getNombre();
        // La entidad solo guarda fecha, no hora: el correo lo indica explícitamente.
        return new TratamientoCorreo(medicamento, null, veterinario);
    }

    /** Error uniforme cuando la mascota fue borrada entre el commit y el envío. */
    private RecursoNoEncontradoException mascotaNoEncontrada(Long mascotaId) {
        return new RecursoNoEncontradoException(
                "No se encontró la mascota con identificador " + mascotaId + ".");
    }
}
