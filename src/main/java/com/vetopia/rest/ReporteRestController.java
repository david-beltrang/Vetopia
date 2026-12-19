package com.vetopia.rest;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vetopia.reportes.model.ArchivoGenerado;
import com.vetopia.reportes.model.FormatoReporte;
import com.vetopia.reportes.service.ReporteService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Endpoints de descarga de historial, ventas e inventario en PDF o Excel. */
@RestController
@RequestMapping("/api/reportes")
@CrossOrigin(origins = "http://localhost:4200", exposedHeaders = "Content-Disposition")
@Validated
@Tag(name = "Reportes", description = "Exportación de historial médico, ventas e inventario")
public class ReporteRestController {

    @Autowired
    private ReporteService reporteService;

    /** Historial clínico: el servicio verifica que el cliente sea el dueño. */
    @Operation(summary = "Descarga el historial médico de una mascota en PDF o XLSX")
    @GetMapping("/mascotas/{id}/historial")
    public ResponseEntity<byte[]> descargarHistorial(
            @PathVariable Long id,
            @RequestParam(defaultValue = "pdf") String formato) {
        return responder(reporteService.generarHistorial(id, FormatoReporte.desdeTexto(formato)));
    }

    /** Ventas del mes: el mes y el año por omisión son los del reloj de la aplicación. */
    @Operation(summary = "Descarga el reporte de ventas de un mes en PDF o XLSX")
    @GetMapping("/ventas")
    public ResponseEntity<byte[]> descargarVentas(
            @RequestParam(required = false) @Min(value = 1, message = "El mes debe estar entre 1 y 12.")
            @Max(value = 12, message = "El mes debe estar entre 1 y 12.") Integer mes,
            @RequestParam(required = false) @Min(value = 2000, message = "El año debe ser mayor o igual a 2000.")
            Integer anio,
            @RequestParam(defaultValue = "pdf") String formato) {
        return responder(reporteService.generarVentas(mes, anio, FormatoReporte.desdeTexto(formato)));
    }

    /** Cobros del mes, con el mismo periodo que el reporte de ventas. */
    @Operation(summary = "Descarga el reporte de cobros de un mes en PDF o XLSX")
    @GetMapping("/cobros")
    public ResponseEntity<byte[]> descargarCobros(
            @RequestParam(required = false) @Min(value = 1, message = "El mes debe estar entre 1 y 12.")
            @Max(value = 12, message = "El mes debe estar entre 1 y 12.") Integer mes,
            @RequestParam(required = false) @Min(value = 2000, message = "El año debe ser mayor o igual a 2000.")
            Integer anio,
            @RequestParam(defaultValue = "pdf") String formato) {
        return responder(reporteService.generarCobros(mes, anio, FormatoReporte.desdeTexto(formato)));
    }

    /** Inventario actual, con los medicamentos bajo umbral al inicio. */
    @Operation(summary = "Descarga el inventario actual en PDF o XLSX")
    @GetMapping("/inventario")
    public ResponseEntity<byte[]> descargarInventario(
            @RequestParam(defaultValue = "pdf") String formato) {
        return responder(reporteService.generarInventario(FormatoReporte.desdeTexto(formato)));
    }

    /** Único punto de armado de la respuesta: evita repetir cabeceras en cada endpoint. */
    private ResponseEntity<byte[]> responder(ArchivoGenerado archivo) {
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(archivo.nombre(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.parseMediaType(archivo.contentType()))
                .body(archivo.contenido());
    }
}
