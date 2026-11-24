package com.vetopia.reportes.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.vetopia.comun.formato.NombreArchivo;
import com.vetopia.exception.ParametroInvalidoException;
import com.vetopia.reportes.generador.GeneradorReporteFactory;
import com.vetopia.reportes.model.ArchivoGenerado;
import com.vetopia.reportes.model.FormatoReporte;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.service.seguridad.AccesoAdministradorService;
import com.vetopia.service.seguridad.AccesoMascotaService;

/** Orquesta acceso, construcción del modelo neutral y generación del archivo. */
@Service
public class ReporteService {

    @Autowired
    private HistorialMascotaReporteBuilder historialBuilder;

    @Autowired
    private VentasReporteBuilder ventasBuilder;

    @Autowired
    private InventarioReporteBuilder inventarioBuilder;

    @Autowired
    private CobrosReporteBuilder cobrosBuilder;

    @Autowired
    private GeneradorReporteFactory generadorFactory;

    @Autowired
    private AccesoMascotaService accesoMascotaService;

    @Autowired
    private AccesoAdministradorService accesoAdministradorService;

    @Autowired
    @Qualifier("relojReportes")
    private Clock reloj;

    @Value("${app.zona-horaria:America/Bogota}")
    private String zonaHoraria;

    /** Historial clínico: veterinario o dueño de la mascota. */
    public ArchivoGenerado generarHistorial(Long mascotaId, FormatoReporte formato) {
        accesoMascotaService.verificarAcceso(mascotaId, "historial");
        ReporteTabular reporte = historialBuilder.construir(mascotaId);
        LocalDate hoy = NombreArchivo.hoy(reloj, zonaHoraria);
        String nombre = NombreArchivo.historial(reporte.datos().get(0).valor().toString(),
                hoy, formato.extension());
        return generar(reporte, formato, nombre);
    }

    /** Ventas del mes: mes/año nulos significan el mes actual según el reloj. */
    public ArchivoGenerado generarVentas(Integer mes, Integer anio, FormatoReporte formato) {
        accesoAdministradorService.verificarAdmin();
        YearMonth actual = YearMonth.now(reloj.withZone(java.time.ZoneId.of(zonaHoraria)));
        int mesEfectivo = mes == null ? actual.getMonthValue() : mes;
        int anioEfectivo = anio == null ? actual.getYear() : anio;
        if (mesEfectivo < 1 || mesEfectivo > 12) {
            throw new ParametroInvalidoException("El mes debe estar entre 1 y 12.");
        }
        if (anioEfectivo < 2000) {
            throw new ParametroInvalidoException("El año debe ser mayor o igual a 2000.");
        }
        if (YearMonth.of(anioEfectivo, mesEfectivo).isAfter(actual)) {
            throw new ParametroInvalidoException("No se puede consultar un mes futuro.");
        }
        ReporteTabular reporte = ventasBuilder.construir(mesEfectivo, anioEfectivo);
        return generar(reporte, formato,
                NombreArchivo.ventas(anioEfectivo, mesEfectivo, formato.extension()));
    }

    /** Cobros del mes: mismos filtros Mes/Año que el reporte de ventas. */
    public ArchivoGenerado generarCobros(Integer mes, Integer anio, FormatoReporte formato) {
        accesoAdministradorService.verificarAdmin();
        YearMonth actual = YearMonth.now(reloj.withZone(java.time.ZoneId.of(zonaHoraria)));
        int mesEfectivo = mes == null ? actual.getMonthValue() : mes;
        int anioEfectivo = anio == null ? actual.getYear() : anio;
        if (mesEfectivo < 1 || mesEfectivo > 12) {
            throw new ParametroInvalidoException("El mes debe estar entre 1 y 12.");
        }
        if (anioEfectivo < 2000) {
            throw new ParametroInvalidoException("El año debe ser mayor o igual a 2000.");
        }
        if (YearMonth.of(anioEfectivo, mesEfectivo).isAfter(actual)) {
            throw new ParametroInvalidoException("No se puede consultar un mes futuro.");
        }
        ReporteTabular reporte = cobrosBuilder.construir(mesEfectivo, anioEfectivo);
        return generar(reporte, formato,
                NombreArchivo.cobros(anioEfectivo, mesEfectivo, formato.extension()));
    }

    /** Inventario actual de medicamentos. */
    public ArchivoGenerado generarInventario(FormatoReporte formato) {
        accesoAdministradorService.verificarAdmin();
        ReporteTabular reporte = inventarioBuilder.construir();
        LocalDate hoy = NombreArchivo.hoy(reloj, zonaHoraria);
        return generar(reporte, formato, NombreArchivo.inventario(hoy, formato.extension()));
    }

    /** Convierte el modelo neutral a bytes con el Strategy correspondiente. */
    private ArchivoGenerado generar(ReporteTabular reporte, FormatoReporte formato, String nombre) {
        byte[] contenido = generadorFactory.obtener(formato).generar(reporte);
        return new ArchivoGenerado(nombre, formato.contentType(), contenido);
    }
}
