package com.vetopia.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vetopia.dto.cobro.ComprobantePagoDTO;
import com.vetopia.dto.cobro.CuentaCobroDTO;
import com.vetopia.pdf.ComprobantePdfGenerator;
import com.vetopia.service.cobro.CobroService;

import io.swagger.v3.oas.annotations.Operation;

/** Cuentas de cobro y pago simulado del portal del cliente. */
@RestController
@RequestMapping("/api/cliente/cuentas")
@CrossOrigin(origins = "http://localhost:4200", exposedHeaders = "Content-Disposition")
public class CobroRestController {

    @Autowired
    private CobroService cobroService;

    @Autowired
    private ComprobantePdfGenerator comprobantePdfGenerator;

    @Operation(summary = "Lista las cuentas de cobro del cliente autenticado")
    @GetMapping
    public List<CuentaCobroDTO> listar() {
        return cobroService.listarDelCliente(correoAutenticado());
    }

    @Operation(summary = "Obtiene una cuenta de cobro validando la propiedad de la mascota")
    @GetMapping("/{facturaId}")
    public CuentaCobroDTO obtener(@PathVariable Long facturaId) {
        return cobroService.obtenerDelCliente(facturaId, correoAutenticado());
    }

    @Operation(summary = "Confirma el pago de la cuenta de cobro")
    @PostMapping("/{facturaId}/pagar")
    public ComprobantePagoDTO pagar(@PathVariable Long facturaId) {
        return cobroService.pagarSimulado(facturaId, correoAutenticado());
    }

    @Operation(summary = "Descarga el comprobante PDF de una factura pagada")
    @GetMapping("/{facturaId}/comprobante")
    public ResponseEntity<byte[]> descargarComprobante(@PathVariable Long facturaId) {
        ComprobantePagoDTO comprobante = cobroService.obtenerComprobante(facturaId, correoAutenticado());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"comprobante-" + facturaId + ".pdf\"")
                .body(comprobantePdfGenerator.generar(comprobante));
    }

    private String correoAutenticado() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
