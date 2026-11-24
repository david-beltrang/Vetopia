package com.vetopia.rest;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vetopia.dto.facturacion.ActualizarTarifaDTO;
import com.vetopia.dto.facturacion.TarifaDTO;
import com.vetopia.service.facturacion.ConfiguracionService;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;

/** Endpoints administrativos de la tarifa diaria de hospitalización. */
@RestController
@RequestMapping("/api/admin/configuracion")
@CrossOrigin(origins = "http://localhost:4200")
public class ConfiguracionRestController {

    @Autowired
    private ConfiguracionService configuracionService;

    @Value("${app.frontend.url:http://localhost:4200}")
    private String urlFrontend;

    /** URL pública usada en los correos de cuenta de cobro. */
    @Operation(summary = "Consulta la URL del portal incluida en los correos")
    @GetMapping("/frontend-url")
    public Map<String, String> obtenerUrlFrontend() {
        return Map.of("url", urlFrontend);
    }

    /** Consulta la tarifa diaria vigente. */
    // TODO(Feature 13): restringir a ROL_ADMIN
    @Operation(summary = "Consulta la tarifa diaria de hospitalización")
    @GetMapping("/tarifa")
    public TarifaDTO obtenerTarifa() {
        return new TarifaDTO(configuracionService.obtenerTarifaDiaria());
    }

    /** Actualiza la tarifa diaria de la clínica. */
    // TODO(Feature 13): restringir a ROL_ADMIN
    @Operation(summary = "Actualiza la tarifa diaria de hospitalización")
    @PutMapping("/tarifa")
    public TarifaDTO actualizarTarifa(@Valid @RequestBody ActualizarTarifaDTO solicitud) {
        configuracionService.actualizarTarifaDiaria(solicitud.getTarifaDiaria());
        return new TarifaDTO(configuracionService.obtenerTarifaDiaria());
    }
}
