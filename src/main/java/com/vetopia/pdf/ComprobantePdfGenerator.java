package com.vetopia.pdf;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.vetopia.comun.formato.FormatoMoneda;
import com.vetopia.comun.pdf.PdfComponentes;
import com.vetopia.dto.cobro.ComprobantePagoDTO;

/** Genera el comprobante del pago simulado confirmado por el backend. */
@Component
public class ComprobantePdfGenerator {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern(
            "dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-CO"));

    /** Construye el comprobante en memoria y devuelve sus bytes PDF. */
    public byte[] generar(ComprobantePagoDTO comprobante) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(com.lowagie.text.PageSize.A4, 40f, 40f, 40f, 40f);
        try {
            PdfWriter.getInstance(documento, salida);
            documento.open();
            documento.add(PdfComponentes.cabecera(
                    "COMPROBANTE DE PAGO SIMULADO",
                    "Factura Nro. " + comprobante.facturaId()));
            documento.add(new Paragraph(" "));
            documento.add(new Paragraph(
                    "Este documento acredita un pago simulado. No se realizó ningún cargo real.",
                    PdfComponentes.SECCION));
            documento.add(new Paragraph(" "));

            PdfPTable datos = new PdfPTable(2);
            datos.setWidthPercentage(100f);
            agregarFila(datos, "Referencia de pago", comprobante.referenciaPago());
            agregarFila(datos, "Factura", "Nro. " + comprobante.facturaId());
            agregarFila(datos, "Valor pagado", FormatoMoneda.copConSufijo(comprobante.total()));
            agregarFila(datos, "Fecha y hora", formatear(comprobante.fechaPago()));
            agregarFila(datos, "Proveedor", "Simulado (sin cargo)");
            documento.add(datos);
            documento.add(new Paragraph(" "));
            documento.add(new Paragraph(comprobante.mensaje(), PdfComponentes.NORMAL));
            documento.add(new Paragraph("Vetopia - Hospital Veterinario del Futuro", PdfComponentes.NORMAL));
        } catch (DocumentException ex) {
            throw new IllegalStateException("No se pudo generar el comprobante de pago.", ex);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return salida.toByteArray();
    }

    private void agregarFila(PdfPTable tabla, String etiqueta, String valor) {
        PdfPCell celdaEtiqueta = new PdfPCell(new Phrase(etiqueta, PdfComponentes.ENCABEZADO_DATOS));
        celdaEtiqueta.setBorder(0);
        tabla.addCell(celdaEtiqueta);
        PdfPCell celdaValor = new PdfPCell(new Phrase(valor == null ? "-" : valor, PdfComponentes.NORMAL));
        celdaValor.setBorder(0);
        tabla.addCell(celdaValor);
    }

    private String formatear(LocalDateTime fecha) {
        return fecha == null ? "-" : fecha.format(FECHA_HORA);
    }
}
