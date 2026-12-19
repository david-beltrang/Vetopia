package com.vetopia.reportes.model;

import java.time.LocalDateTime;
import java.util.List;

/** Modelo neutral de un reporte: los generadores solo lo convierten a bytes. */
public record ReporteTabular(
        String titulo,
        String subtitulo,
        List<Dato> datos,
        List<SeccionReporte> secciones,
        LocalDateTime generadoEn) {

    public ReporteTabular {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título del reporte es obligatorio.");
        }
        datos = datos == null ? List.of() : List.copyOf(datos);
        secciones = secciones == null ? List.of() : List.copyOf(secciones);
        generadoEn = generadoEn == null ? LocalDateTime.now() : generadoEn;
    }
}
