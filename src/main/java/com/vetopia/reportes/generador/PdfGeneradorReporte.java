package com.vetopia.reportes.generador;

import java.io.ByteArrayOutputStream;

import org.springframework.stereotype.Component;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.vetopia.comun.pdf.PdfComponentes;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.FormatoReporte;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.model.SeccionReporte;

/** Genera PDF a partir del modelo neutral usando los componentes compartidos. */
@Component
public class PdfGeneradorReporte implements GeneradorReporte {

    @Override
    public FormatoReporte formato() {
        return FormatoReporte.PDF;
    }

    @Override
    public byte[] generar(ReporteTabular reporte) {
        boolean horizontal = reporte.secciones().stream()
                .anyMatch(seccion -> seccion.columnas().size() > 6);
        Rectangle pagina = horizontal ? PageSize.A4.rotate() : PageSize.A4;
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(pagina, 40f, 40f, 40f, 40f);
        try {
            PdfWriter escritor = PdfWriter.getInstance(documento, salida);
            PdfComponentes.configurarPie(escritor, reporte.generadoEn());
            documento.open();
            documento.add(PdfComponentes.cabecera(reporte.titulo(), reporte.subtitulo()));
            documento.add(new Paragraph(" "));
            agregarDatos(documento, reporte.datos());
            for (SeccionReporte seccion : reporte.secciones()) {
                agregarSeccion(documento, seccion);
            }
        } catch (DocumentException ex) {
            throw new IllegalStateException("No se pudo generar el PDF del reporte.", ex);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return salida.toByteArray();
    }

    /** Bloque de resumen clave-valor. */
    private void agregarDatos(Document documento, java.util.List<Dato> datos) throws DocumentException {
        if (datos.isEmpty()) {
            return;
        }
        PdfPTable tabla = new PdfPTable(2);
        tabla.setWidthPercentage(100f);
        for (Dato dato : datos) {
            agregarCeldaDato(tabla, dato.etiqueta(), true);
            agregarCeldaDato(tabla, PdfComponentes.formatear(dato.valor(), dato.tipo()), false);
        }
        documento.add(tabla);
        documento.add(new Paragraph(" "));
    }

    private void agregarCeldaDato(PdfPTable tabla, String texto, boolean etiqueta) {
        com.lowagie.text.pdf.PdfPCell celda = new com.lowagie.text.pdf.PdfPCell(
                new com.lowagie.text.Phrase(PdfComponentes.seguro(texto),
                        etiqueta ? PdfComponentes.ENCABEZADO_DATOS : PdfComponentes.NORMAL));
        celda.setBorder(0);
        celda.setPadding(3f);
        tabla.addCell(celda);
    }

    /** Cada sección muestra su título, un mensaje vacío o su tabla. */
    private void agregarSeccion(Document documento, SeccionReporte seccion) throws DocumentException {
        documento.add(new Paragraph(PdfComponentes.seguro(seccion.titulo()), PdfComponentes.SECCION));
        if (seccion.filas().isEmpty()) {
            documento.add(new Paragraph(PdfComponentes.seguro(seccion.mensajeVacio()), PdfComponentes.NORMAL));
            documento.add(new Paragraph(" "));
            return;
        }
        PdfPTable tabla = PdfComponentes.tabla(seccion.columnas(), null);
        for (int indice = 0; indice < seccion.filas().size(); indice++) {
            PdfComponentes.agregarFila(tabla, seccion.filas().get(indice), seccion.columnas(),
                    indice, seccion.filasResaltadas().contains(indice), false);
        }
        if (seccion.filaTotales() != null) {
            PdfComponentes.agregarFila(tabla, seccion.filaTotales(), seccion.columnas(),
                    seccion.filas().size(), false, true);
        }
        documento.add(tabla);
        documento.add(new Paragraph(" "));
    }
}
