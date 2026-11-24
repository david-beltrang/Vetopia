package com.vetopia.rest;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vetopia.dto.cobro.CobroResumenDTO;
import com.vetopia.service.cobro.CobroService;

import io.swagger.v3.oas.annotations.Operation;

/** Reenvío de cuentas y resumen de cobros para el personal de la clínica. */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:4200")
public class CuentaCobroAdminRestController {

    @Autowired
    private CobroService cobroService;

    @Operation(summary = "Reenvía la cuenta de cobro de una factura")
    @PostMapping("/veterinario/facturas/{id}/reenviar-cuenta")
    public Map<String, String> reenviarComoVeterinario(@PathVariable Long id) {
        return reenviar(id);
    }

    @Operation(summary = "Reenvía la cuenta de cobro de una factura")
    @PostMapping("/admin/facturas/{id}/reenviar-cuenta")
    public Map<String, String> reenviarComoAdmin(@PathVariable Long id) {
        return reenviar(id);
    }

    @Operation(summary = "Indicadores de cobros pendientes, enviados y pagados")
    @GetMapping("/admin/cobros/resumen")
    public CobroResumenDTO resumen() {
        return cobroService.obtenerResumen();
    }

    private Map<String, String> reenviar(Long id) {
        cobroService.reenviarCuenta(id);
        return Map.of("mensaje", "La cuenta de cobro fue enviada al correo del cliente.");
    }
}
