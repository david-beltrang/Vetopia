package com.vetopia.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vetopia.dto.ActualizarUmbralDTO;
import com.vetopia.dto.AlertaInventarioDTO;
import com.vetopia.service.inventario.InventarioService;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;

/** Endpoints administrativos de alertas de inventario y umbrales mínimos. */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:4200")
public class InventarioRestController {

    @Autowired
    private InventarioService inventarioService;

    /** Lista los medicamentos que están por debajo de su umbral mínimo. */
    // TODO(Feature 13): restringir a ROL_ADMIN
    @Operation(summary = "Lista las alertas de inventario por debajo del umbral mínimo")
    @GetMapping("/inventario/alertas")
    public List<AlertaInventarioDTO> obtenerAlertas() {
        return inventarioService.obtenerAlertas();
    }

    /** Cambia el umbral mínimo de un medicamento del inventario. */
    // TODO(Feature 13): restringir a ROL_ADMIN
    @Operation(summary = "Actualiza el umbral mínimo de un medicamento")
    @PutMapping("/medicamentos/{id}/umbral")
    public ResponseEntity<Void> actualizarUmbral(@PathVariable Long id,
            @Valid @RequestBody ActualizarUmbralDTO solicitud) {
        inventarioService.actualizarUmbral(id, solicitud.getUmbralMinimo());
        return ResponseEntity.noContent().build();
    }
}
