package com.vetopia.reportes.generador;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import com.vetopia.comun.formato.EstiloReporte;
import com.vetopia.reportes.model.ColumnaReporte;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.FormatoReporte;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.model.SeccionReporte;
import com.vetopia.reportes.model.TipoColumna;

/** Genera XLSX con una hoja por sección más "Resumen", usando POI en streaming. */
@Component
public class ExcelGeneradorReporte implements GeneradorReporte {

    private static final int ANCHO_COLUMNA = 16 * 256;

    @Override
    public FormatoReporte formato() {
        return FormatoReporte.XLSX;
    }

    @Override
    public byte[] generar(ReporteTabular reporte) {
        SXSSFWorkbook libro = new SXSSFWorkbook(100);
        try {
            Estilos estilos = new Estilos(libro);
            Set<String> nombres = new HashSet<>();
            Sheet resumen = libro.createSheet("Resumen");
            nombres.add("Resumen");
            escribirResumen(resumen, reporte, estilos);
            for (SeccionReporte seccion : reporte.secciones()) {
                Sheet hoja = libro.createSheet(nombreUnico(seccion.titulo(), nombres));
                escribirSeccion(hoja, seccion, estilos);
            }
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo generar el Excel del reporte.", ex);
        } finally {
            libro.dispose();
        }
    }

    /** Hoja inicial con título, subtítulo y datos del resumen. */
    private void escribirResumen(Sheet hoja, ReporteTabular reporte, Estilos estilos) {
        Row titulo = hoja.createRow(0);
        celdaTexto(titulo, 0, reporte.titulo(), estilos.titulo);
        Row subtitulo = hoja.createRow(1);
        celdaTexto(subtitulo, 0, reporte.subtitulo(), estilos.normal);
        int fila = 3;
        for (Dato dato : reporte.datos()) {
            Row renglon = hoja.createRow(fila++);
            celdaTexto(renglon, 0, dato.etiqueta(), estilos.etiqueta);
            celdaValor(renglon, 1, dato.valor(), dato.tipo(), estilos, false, false);
        }
        hoja.setColumnWidth(0, 28 * 256);
        hoja.setColumnWidth(1, ANCHO_COLUMNA);
    }

    /** Una hoja por sección, con encabezado congelado, autofiltro y totales. */
    private void escribirSeccion(Sheet hoja, SeccionReporte seccion, Estilos estilos) {
        List<ColumnaReporte> columnas = seccion.columnas();
        Row encabezado = hoja.createRow(0);
        for (int i = 0; i < columnas.size(); i++) {
            celdaTexto(encabezado, i, columnas.get(i).encabezado(), estilos.encabezado);
        }
        if (seccion.filas().isEmpty()) {
            celdaTexto(hoja.createRow(1), 0, seccion.mensajeVacio(), estilos.normal);
        } else {
            for (int indice = 0; indice < seccion.filas().size(); indice++) {
                Row fila = hoja.createRow(indice + 1);
                List<Object> valores = seccion.filas().get(indice);
                boolean resaltada = seccion.filasResaltadas().contains(indice);
                for (int columna = 0; columna < valores.size(); columna++) {
                    celdaValor(fila, columna, valores.get(columna), columnas.get(columna).tipo(),
                            estilos, resaltada, false);
                }
            }
            if (seccion.filaTotales() != null) {
                Row fila = hoja.createRow(seccion.filas().size() + 1);
                for (int columna = 0; columna < seccion.filaTotales().size(); columna++) {
                    celdaValor(fila, columna, seccion.filaTotales().get(columna),
                            columnas.get(columna).tipo(), estilos, false, true);
                }
            }
            hoja.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(
                    0, seccion.filas().size(), 0, columnas.size() - 1));
        }
        hoja.createFreezePane(0, 1);
        for (int i = 0; i < columnas.size(); i++) {
            hoja.setColumnWidth(i, ANCHO_COLUMNA);
        }
    }

    private void celdaTexto(Row fila, int columna, String texto, CellStyle estilo) {
        Cell celda = fila.createCell(columna);
        celda.setCellValue(texto == null ? "-" : texto);
        celda.setCellStyle(estilo);
    }

    /** Escribe celdas numéricas reales para moneda, enteros y fechas. */
    private void celdaValor(Row fila, int columna, Object valor, TipoColumna tipo,
            Estilos estilos, boolean resaltada, boolean total) {
        Cell celda = fila.createCell(columna);
        if (valor == null) {
            celda.setCellStyle(estilos.estilo(TipoColumna.TEXTO, resaltada, total));
            return;
        }
        switch (tipo) {
            case MONEDA, ENTERO -> celda.setCellValue(((Number) valor).doubleValue());
            case FECHA -> {
                if (valor instanceof LocalDate fecha) {
                    celda.setCellValue(Date.from(fecha.atStartOfDay(ZoneId.systemDefault()).toInstant()));
                } else {
                    celda.setCellValue(valor.toString());
                }
            }
            case TEXTO -> celda.setCellValue(valor.toString());
        }
        celda.setCellStyle(estilos.estilo(tipo, resaltada, total));
    }

    /** Sanitiza y evita nombres duplicados (Excel limita el nombre a 31 caracteres). */
    private String nombreUnico(String titulo, Set<String> usados) {
        String base = titulo == null ? "Hoja" : titulo
                .replaceAll("[^\\p{L}\\p{N} ._-]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (base.isEmpty()) {
            base = "Hoja";
        }
        if (base.length() > 31) {
            base = base.substring(0, 31);
        }
        String nombre = base;
        int sufijo = 2;
        while (usados.contains(nombre)) {
            String propuesto = base + "_" + sufijo++;
            nombre = propuesto.length() > 31 ? propuesto.substring(0, 31) : propuesto;
        }
        usados.add(nombre);
        return nombre;
    }

    /** Estilos creados una sola vez por libro, agrupados por tipo y estado. */
    private static final class Estilos {

        private final Map<String, CellStyle> cache = new HashMap<>();
        private final CellStyle titulo;
        private final CellStyle etiqueta;
        private final CellStyle normal;
        private final CellStyle encabezado;

        private Estilos(SXSSFWorkbook libro) {
            titulo = crear(libro, null, true, false, false, null);
            etiqueta = crear(libro, null, true, false, false, null);
            normal = crear(libro, null, false, false, false, null);
            encabezado = crear(libro, Integer.valueOf(EstiloReporte.COLOR_PRIMARIO), true, false, false, null);
            Font fuenteTitulo = libro.createFont();
            fuenteTitulo.setBold(true);
            fuenteTitulo.setFontHeightInPoints((short) 14);
            titulo.setFont(fuenteTitulo);
            Font fuenteEncabezado = libro.createFont();
            fuenteEncabezado.setBold(true);
            fuenteEncabezado.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            encabezado.setFont(fuenteEncabezado);

            for (TipoColumna tipo : TipoColumna.values()) {
                for (boolean resaltada : new boolean[] { false, true }) {
                    for (boolean total : new boolean[] { false, true }) {
                        String formato = switch (tipo) {
                            case MONEDA -> EstiloReporte.FORMATO_MONEDA_EXCEL;
                            case ENTERO -> EstiloReporte.FORMATO_ENTERO_EXCEL;
                            case FECHA -> EstiloReporte.FORMATO_FECHA_EXCEL;
                            case TEXTO -> null;
                        };
                        cache.put(clave(tipo, resaltada, total),
                                crear(libro, resaltada ? Integer.valueOf(EstiloReporte.COLOR_RESALTADO) : null,
                                        total, resaltada, total, formato));
                    }
                }
            }
        }

        private CellStyle estilo(TipoColumna tipo, boolean resaltada, boolean total) {
            return cache.get(clave(tipo, resaltada, total));
        }

        private String clave(TipoColumna tipo, boolean resaltada, boolean total) {
            return tipo + ":" + resaltada + ":" + total;
        }

        private CellStyle crear(SXSSFWorkbook libro, Integer colorFondo, boolean negrita,
                boolean resaltada, boolean total, String formato) {
            CellStyle estilo = libro.createCellStyle();
            if (colorFondo != null || resaltada) {
                estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                estilo.setFillForegroundColor((short) (colorFondo != null
                        ? colorFondo.intValue() : EstiloReporte.COLOR_RESALTADO));
            }
            if (negrita) {
                Font fuente = libro.createFont();
                fuente.setBold(true);
                estilo.setFont(fuente);
            }
            if (formato != null) {
                estilo.setDataFormat(libro.createDataFormat().getFormat(formato));
            }
            if (total) {
                estilo.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
            }
            return estilo;
        }
    }
}
