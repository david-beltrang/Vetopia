package com.vetopia.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vetopia.dto.facturacion.CuentaDTO;
import com.vetopia.dto.facturacion.FacturaDTO;
import com.vetopia.dto.facturacion.FacturaResumenDTO;
import com.vetopia.entities.Factura;
import com.vetopia.pdf.FacturaPdfGenerator;
import com.vetopia.service.facturacion.FacturacionService;

import io.swagger.v3.oas.annotations.Operation;

/** Endpoints de cuenta, alta facturada, consulta y descarga de facturas. */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:4200")
public class FacturacionRestController {

    @Autowired
    private FacturacionService facturacionService;

    @Autowired
    private FacturaPdfGenerator facturaPdfGenerator;

    /** Cuenta en tiempo real de la hospitalización de una mascota. */
    // TODO(Feature 13): restringir a ROL_VETERINARIO
    @Operation(summary = "Calcula la cuenta parcial de una hospitalización sin persistir cambios")
    @GetMapping("/mascotas/{id}/cuenta")
    public CuentaDTO calcularCuenta(@PathVariable Long id) {
        return facturacionService.calcularCuentaParcial(id);
    }

    /** Da de alta la mascota y emite su factura. */
    // TODO(Feature 13): restringir a ROL_VETERINARIO
    @Operation(summary = "Da de alta una mascota activa y emite su factura")
    @PostMapping("/mascotas/{id}/alta")
    public FacturaDTO darDeAlta(@PathVariable Long id) {
        Factura factura = facturacionService.darDeAltaYFacturar(id);
        return facturacionService.obtenerFactura(factura.getId());
    }

    /** Lista las facturas emitidas para una mascota. */
    // TODO(Feature 13): restringir a ROL_VETERINARIO o al dueño de la mascota
    @Operation(summary = "Lista las facturas de una mascota")
    @GetMapping("/mascotas/{id}/facturas")
    public List<FacturaResumenDTO> listarFacturas(@PathVariable Long id) {
        return facturacionService.listarFacturasDeMascota(id);
    }

    /** Devuelve el detalle completo de una factura. */
    // TODO(Feature 13): restringir a ROL_VETERINARIO o al dueño de la mascota
    @Operation(summary = "Obtiene el detalle de una factura")
    @GetMapping("/facturas/{id}")
    public FacturaDTO obtenerFactura(@PathVariable Long id) {
        return facturacionService.obtenerFactura(id);
    }

    /** Genera el PDF de una factura para descargar en el navegador. */
    // TODO(Feature 13): restringir a ROL_VETERINARIO o al dueño de la mascota
    @Operation(summary = "Descarga una factura en formato PDF")
    @GetMapping("/facturas/{id}/pdf")
    public ResponseEntity<byte[]> descargarPdf(@PathVariable Long id) {
        byte[] pdf = facturaPdfGenerator.generar(facturacionService.obtenerFactura(id));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"factura-" + id + ".pdf\"")
                .body(pdf);
    }
}
