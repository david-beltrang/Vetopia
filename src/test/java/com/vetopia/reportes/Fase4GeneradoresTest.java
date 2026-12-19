package com.vetopia.reportes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.vetopia.comun.formato.FormatoMoneda;
import com.vetopia.reportes.generador.ExcelGeneradorReporte;
import com.vetopia.reportes.generador.PdfGeneradorReporte;
import com.vetopia.reportes.model.ColumnaReporte;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.FormatoReporte;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.model.SeccionReporte;
import com.vetopia.reportes.model.TipoColumna;

/** Pruebas unitarias de los generadores; no levanta el contexto de Spring. */
class Fase4GeneradoresTest {

    private final PdfGeneradorReporte generadorPdf = new PdfGeneradorReporte();
    private final ExcelGeneradorReporte generadorExcel = new ExcelGeneradorReporte();

    private static final List<ColumnaReporte> COLUMNAS = List.of(
            new ColumnaReporte("Medicamento", TipoColumna.TEXTO),
            new ColumnaReporte("Unidades", TipoColumna.ENTERO),
            new ColumnaReporte("Precio", TipoColumna.MONEDA),
            new ColumnaReporte("Fecha", TipoColumna.FECHA));

    @Test
    @DisplayName("T4.1: el PDF abre con PdfReader, tiene páginas y muestra el título")
    void pdfValido() throws Exception {
        byte[] bytes = generadorPdf.generar(reporteBase());

        assertThat(new String(bytes, 0, 4, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
        try (PdfReader lector = new PdfReader(bytes)) {
            assertThat(lector.getNumberOfPages()).isGreaterThanOrEqualTo(1);
            String texto = new PdfTextExtractor(lector).getTextFromPage(1);
            assertThat(texto).contains("Reporte de prueba");
        }
    }

    @Test
    @DisplayName("T4.2: el Excel tiene Resumen + secciones y celdas numéricas reales")
    void excelValido() throws Exception {
        byte[] bytes = generadorExcel.generar(reporteBase());

        try (Workbook libro = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(libro.getNumberOfSheets()).isEqualTo(3);
            assertThat(libro.getSheetName(0)).isEqualTo("Resumen");
            assertThat(libro.getSheetName(1)).isEqualTo("Detalle");
            assertThat(libro.getSheetName(2)).isEqualTo("Totales");

            Sheet hoja = libro.getSheet("Detalle");
            Row encabezado = hoja.getRow(0);
            assertThat(encabezado.getCell(0).getStringCellValue()).isEqualTo("Medicamento");
            assertThat(encabezado.getCell(1).getStringCellValue()).isEqualTo("Unidades");

            Row fila = hoja.getRow(1);
            assertThat(fila.getCell(1).getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(fila.getCell(1).getNumericCellValue()).isEqualTo(3.0);
            assertThat(fila.getCell(2).getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(fila.getCell(2).getNumericCellValue()).isEqualTo(45000.0);
            assertThat(libro.getSheet("Totales").getRow(1).getCell(2).getNumericCellValue())
                    .isEqualTo(45000.0);
        }
    }

    @Test
    @DisplayName("T4.3: una sección vacía muestra mensajeVacio en ambos formatos")
    void seccionVacia() throws Exception {
        ReporteTabular reporte = new ReporteTabular("Reporte vacío", "Sin movimientos", List.of(),
                List.of(SeccionReporte.vacia("Sin datos", COLUMNAS, "No hay datos para este reporte.")),
                LocalDateTime.of(2026, 11, 22, 10, 0));

        byte[] pdf = generadorPdf.generar(reporte);
        try (PdfReader lector = new PdfReader(pdf)) {
            assertThat(new PdfTextExtractor(lector).getTextFromPage(1)).contains("No hay datos");
        }

        try (Workbook libro = new XSSFWorkbook(new ByteArrayInputStream(generadorExcel.generar(reporte)))) {
            assertThat(libro.getSheet("Sin datos").getRow(1).getCell(0).getStringCellValue())
                    .isEqualTo("No hay datos para este reporte.");
        }
    }

    @Test
    @DisplayName("T4.4: caracteres especiales no rompen los generadores y sanean nombres de hoja")
    void caracteresEspeciales() throws Exception {
        ReporteTabular reporte = new ReporteTabular(
                "Informe médico ñ 🐶",
                " Clínica [Vetopia]?:/* ",
                List.of(Dato.texto("Paciente", "Firulais 🐾")),
                List.of(SeccionReporte.de("Medicamentos [ayer]?/:* 🐾", COLUMNAS,
                        List.of(List.of("Ñandú 🐾", 1L, 100L, LocalDate.of(2026, 11, 22))))),
                LocalDateTime.of(2026, 11, 22, 10, 0));

        assertThatCode(() -> generadorPdf.generar(reporte)).doesNotThrowAnyException();
        byte[] bytes = generadorExcel.generar(reporte);
        try (Workbook libro = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            String nombre = libro.getSheetName(1);
            assertThat(nombre).hasSizeLessThanOrEqualTo(31)
                    .doesNotContain("[", "]", "?", "*", "/", "\\", ":");
        }
    }

    @Test
    @DisplayName("T4.5: FormatoMoneda usa COP entero con separadores colombianos")
    void formatoMoneda() {
        String resultado = FormatoMoneda.cop(1_234_567L)
                .replace('\u00A0', ' ').replaceAll("\\s+", " ");
        assertThat(resultado).contains("1.234.567").doesNotContain(",00");

        assertThat(FormatoReporte.desdeTexto("EXCEL")).isEqualTo(FormatoReporte.XLSX);
        assertThat(FormatoReporte.desdeTexto(null)).isEqualTo(FormatoReporte.PDF);
    }

    private ReporteTabular reporteBase() {
        return new ReporteTabular(
                "Reporte de prueba",
                "Periodo de prueba",
                List.of(Dato.moneda("Ventas", 45000L)),
                List.of(
                        SeccionReporte.de("Detalle", COLUMNAS,
                                List.of(List.of("Medicamento A", 3L, 45000L, LocalDate.of(2026, 11, 22)))),
                        new SeccionReporte("Totales", COLUMNAS,
                                List.of(List.of("Total", 3L, 45000L, LocalDate.of(2026, 11, 22))),
                                null, Set.of(), null)),
                LocalDateTime.of(2026, 11, 22, 10, 0));
    }
}
