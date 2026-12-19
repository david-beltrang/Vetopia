package com.vetopia.rest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vetopia.dto.PaginaDTO;
import com.vetopia.notificaciones.dto.NotificacionDTO;
import com.vetopia.notificaciones.model.EstadoNotificacion;
import com.vetopia.notificaciones.model.TipoNotificacion;
import com.vetopia.notificaciones.service.NotificacionService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** Consulta y reintento de la bitácora de correos, solo para administradores. */
// TODO(Feature 13): restringir a ROL_ADMIN con @PreAuthorize en este controlador.
@RestController
@RequestMapping("/api/admin/notificaciones")
@CrossOrigin(origins = "http://localhost:4200")
@Validated
public class NotificacionRestController {

    @Autowired
    private NotificacionService notificacionService;

    /** Devuelve una página de notificaciones con filtros opcionales. */
    @Operation(summary = "Lista la bitácora de correos con filtros y paginación")
    @GetMapping
    public PaginaDTO<NotificacionDTO> listar(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) EstadoNotificacion estado,
            @RequestParam(required = false) TipoNotificacion tipo) {
        return notificacionService.listar(page, size, estado, tipo);
    }

    /** Reintenta el envío de una notificación fallida. */
    @Operation(summary = "Reintenta el envío de una notificación fallida")
    @PostMapping("/{id}/reintentar")
    public ResponseEntity<NotificacionDTO> reintentar(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(notificacionService.reintentarComoDTO(id));
    }
}
