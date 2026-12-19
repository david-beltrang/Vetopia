package com.vetopia.reportes.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.Dueno;
import com.vetopia.entities.Tratamiento;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.reportes.model.ColumnaReporte;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.model.SeccionReporte;
import com.vetopia.reportes.model.TipoColumna;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.service.mascota.MascotaService;

/** Construye el historial médico de una mascota desde el servicio de AC33. */
@Component
public class HistorialMascotaReporteBuilder {

    private static final List<ColumnaReporte> COLUMNAS = List.of(
            new ColumnaReporte("Fecha", TipoColumna.FECHA),
            new ColumnaReporte("Medicamento", TipoColumna.TEXTO),
            new ColumnaReporte("Veterinario", TipoColumna.TEXTO),
            new ColumnaReporte("Precio", TipoColumna.MONEDA),
            new ColumnaReporte("Factura", TipoColumna.TEXTO));

    @Autowired
    private MascotaService mascotaService;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Autowired
    @Qualifier("relojReportes")
    private Clock reloj;

    @Value("${app.clinica.nombre:Vetopia}")
    private String nombreClinica;

    /** Arma el reporte sin incluir datos internos como precio de compra o ganancia. */
    @Transactional(readOnly = true)
    public ReporteTabular construir(Long mascotaId) {
        Mascota mascota = mascotaService.obtenerMascotaPorId(mascotaId);
        Dueno dueno = mascota.getDueno();
        List<Tratamiento> tratamientos = tratamientoRepository.findHistorialPorMascota(mascotaId);

        List<List<Object>> filas = tratamientos.stream()
                .map(tratamiento -> List.<Object>of(
                        tratamiento.getFecha(),
                        tratamiento.getDroga() == null ? "-" : tratamiento.getDroga().getNombre(),
                        tratamiento.getVeterinario() == null ? "No asignado" : tratamiento.getVeterinario().getNombre(),
                        tratamiento.getPrecioUnitario() == null ? 0L : tratamiento.getPrecioUnitario(),
                        tratamiento.getFactura() == null ? "En curso" : "N.º " + tratamiento.getFactura().getId()))
                .toList();

        long total = tratamientos.stream()
                .mapToLong(tratamiento -> tratamiento.getPrecioUnitario() == null ? 0L : tratamiento.getPrecioUnitario())
                .sum();
        List<Object> totales = filas.isEmpty() ? null
                : List.of("", "", "Total", total, "");

        SeccionReporte seccion = filas.isEmpty()
                ? SeccionReporte.vacia("Tratamientos", COLUMNAS,
                        "Esta mascota aún no tiene tratamientos registrados.")
                : new SeccionReporte("Tratamientos", COLUMNAS, filas, totales, java.util.Set.of(), null);

        return new ReporteTabular(
                "Historial médico",
                nombreClinica,
                List.of(
                        Dato.texto("Mascota", mascota.getNombre()),
                        Dato.texto("Raza", mascota.getRaza()),
                        Dato.texto("Edad", mascota.getEdad()),
                        Dato.texto("Peso (kg)", mascota.getPesoKg()),
                        Dato.texto("Enfermedad", "No registrada"),
                        Dato.texto("Estado", mascota.getEstado()),
                        new Dato("Ingreso", mascota.getFechaIngreso(), TipoColumna.FECHA),
                        mascota.getFechaAlta() == null
                                ? Dato.texto("Alta", "Hospitalizada")
                                : new Dato("Alta", mascota.getFechaAlta(), TipoColumna.FECHA),
                        Dato.texto("Dueño", dueno == null ? "-" : dueno.getNombre()),
                        Dato.texto("Cédula", dueno == null ? "-" : dueno.getCedula()),
                        Dato.texto("Correo", dueno == null ? "-" : dueno.getCorreo()),
                        Dato.texto("Celular", dueno == null ? "-" : dueno.getCelular())),
                List.of(seccion),
                LocalDateTime.now(reloj));
    }
}
