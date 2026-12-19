package com.vetopia.reportes.model;

import com.vetopia.exception.ParametroInvalidoException;

/** Formatos de exportación soportados por los reportes (Strategy + Factory). */
public enum FormatoReporte {
    PDF("application/pdf", "pdf"),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx");

    private final String contentType;
    private final String extension;

    FormatoReporte(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    /** Acepta {@code pdf}, {@code xlsx} y {@code excel} sin distinguir mayúsculas. */
    public static FormatoReporte desdeTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return PDF;
        }
        return switch (texto.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "pdf" -> PDF;
            case "xlsx", "excel" -> XLSX;
            default -> throw new ParametroInvalidoException(
                    "Formato no soportado. Usa pdf, xlsx o excel.");
        };
    }
}
