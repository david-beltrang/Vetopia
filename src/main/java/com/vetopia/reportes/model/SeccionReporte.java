package com.vetopia.reportes.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Sección tabular de un reporte. Los valores de celda admitidos son
 * {@code String}, {@code Long/Integer}, {@code LocalDate} y {@code null}.
 * Toda la información monetaria usa {@code Long} (COP enteros).
 */
public record SeccionReporte(
        String titulo,
        List<ColumnaReporte> columnas,
        List<List<Object>> filas,
        List<Object> filaTotales,
        Set<Integer> filasResaltadas,
        String mensajeVacio) {

    public SeccionReporte {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título de la sección es obligatorio.");
        }
        if (columnas == null || columnas.isEmpty()) {
            throw new IllegalArgumentException("La sección necesita al menos una columna.");
        }
        columnas = List.copyOf(columnas);
        filas = filas == null ? List.of() : filas.stream().map(SeccionReporte::inmutable).toList();
        filasResaltadas = filasResaltadas == null ? Set.of() : Set.copyOf(filasResaltadas);
        for (List<Object> fila : filas) {
            validarAncho(fila.size(), columnas.size());
        }
        if (filaTotales != null) {
            validarAncho(filaTotales.size(), columnas.size());
            filaTotales = inmutable(filaTotales);
        }
        for (Integer indice : filasResaltadas) {
            if (indice == null || indice < 0 || indice >= filas.size()) {
                throw new IllegalArgumentException("El índice de fila resaltada está fuera de rango.");
            }
        }
        if (filas.isEmpty() && (mensajeVacio == null || mensajeVacio.isBlank())) {
            throw new IllegalArgumentException("Una sección vacía necesita mensajeVacio.");
        }
    }

    /** Copia defensiva que admite celdas {@code null} (List.copyOf no las permite). */
    private static List<Object> inmutable(List<Object> valores) {
        return Collections.unmodifiableList(new ArrayList<>(valores));
    }

    private static void validarAncho(int ancho, int esperado) {
        if (ancho != esperado) {
            throw new IllegalArgumentException(
                    "Cada fila debe tener el mismo número de columnas que la sección.");
        }
    }

    /** Fábrica para secciones con filas y sin resaltados. */
    public static SeccionReporte de(String titulo, List<ColumnaReporte> columnas, List<List<Object>> filas) {
        return new SeccionReporte(titulo, columnas, filas, null, Set.of(), null);
    }

    /** Fábrica para secciones vacías con mensaje explicativo. */
    public static SeccionReporte vacia(String titulo, List<ColumnaReporte> columnas, String mensajeVacio) {
        return new SeccionReporte(titulo, columnas, List.of(), null, Set.of(), mensajeVacio);
    }
}
