package com.vetopia.comun.formato;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;

/** Genera nombres de archivo ASCII seguros para cabeceras HTTP. */
public final class NombreArchivo {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyyMMdd");

    private NombreArchivo() {
        // Solo utilidades estáticas.
    }

    public static String historial(String nombreMascota, LocalDate generado, String extension) {
        return "historial_" + seguro(nombreMascota) + "_" + generado.format(FECHA) + "." + extension;
    }

    public static String ventas(int anio, int mes, String extension) {
        return String.format("ventas_%d-%02d.%s", anio, mes, extension);
    }

    public static String inventario(LocalDate generado, String extension) {
        return "inventario_" + generado.format(FECHA) + "." + extension;
    }

    public static String cobros(int anio, int mes, String extension) {
        return String.format("cobros_%d-%02d.%s", anio, mes, extension);
    }

    /** Fecha en la zona configurada; acepta el reloj inyectable de la aplicación. */
    public static LocalDate hoy(java.time.Clock reloj, String zonaHoraria) {
        return ZonedDateTime.now(reloj.withZone(ZoneId.of(zonaHoraria))).toLocalDate();
    }

    /** Quita tildes y reemplaza cualquier carácter no alfanumérico por guion bajo. */
    public static String seguro(String texto) {
        if (texto == null || texto.isBlank()) {
            return "archivo";
        }
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        String resultado = sinTildes.replaceAll("[^a-zA-Z0-9]+", "_");
        resultado = resultado.replaceAll("^_+|_+$", "");
        return resultado.isEmpty() ? "archivo" : resultado.toLowerCase(java.util.Locale.ROOT);
    }
}
