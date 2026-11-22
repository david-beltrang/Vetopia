package com.vetopia.pdf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.lowagie.text.BadElementException;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.vetopia.dto.facturacion.FacturaDTO;
import com.vetopia.dto.facturacion.TratamientoFacturableDTO;

/** Genera el PDF de una factura a partir de su DTO, sin depender de entidades JPA. */
@Component
public class FacturaPdfGenerator {

    private static final String RUTA_LOGO = "static/images/logo_Vetopia.png";
    private static final Font FUENTE_TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
    private static final Font FUENTE_SECCION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
    private static final Font FUENTE_NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font FUENTE_ENCABEZADO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy",
            Locale.forLanguageTag("es-CO"));

    /** Construye el documento PDF y devuelve sus bytes. */
    public byte[] generar(FacturaDTO factura) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4, 40f, 40f, 40f, 40f);
        try {
            PdfWriter.getInstance(documento, salida);
            documento.open();
            agregarEncabezado(documento, factura);
            agregarDatos(documento, factura);
            agregarTratamientos(documento, factura);
            agregarResumen(documento, factura);
            documento.add(new Paragraph("Vetopia - Hospital Veterinario del Futuro", FUENTE_NORMAL));
        } catch (DocumentException ex) {
            throw new IllegalStateException("No se pudo generar el PDF de la factura.", ex);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return salida.toByteArray();
    }

    /** Dibuja el logo institucional y el título de la factura. */
    private void agregarEncabezado(Document documento, FacturaDTO factura) throws DocumentException {
        PdfPTable cabecera = new PdfPTable(new float[] { 1f, 4f });
        cabecera.setWidthPercentage(100f);

        PdfPCell celdaLogo = new PdfPCell(obtenerLogo());
        celdaLogo.setBorder(0);
        celdaLogo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cabecera.addCell(celdaLogo);

        PdfPCell celdaTitulo = new PdfPCell();
        celdaTitulo.setBorder(0);
        celdaTitulo.addElement(new Paragraph("FACTURA VETOPIA", FUENTE_TITULO));
        celdaTitulo.addElement(new Paragraph("Factura Nro. " + factura.getId(), FUENTE_NORMAL));
        cabecera.addCell(celdaTitulo);
        documento.add(cabecera);
        documento.add(new Paragraph(" "));
    }

    /** Muestra los datos del dueño, la mascota y el periodo hospitalizado. */
    private void agregarDatos(Document documento, FacturaDTO factura) throws DocumentException {
        documento.add(new Paragraph("Datos de la facturación", FUENTE_SECCION));
        PdfPTable datos = new PdfPTable(2);
        datos.setWidthPercentage(100f);
        datos.addCell(celdaDato("Dueño", factura.getDuenoNombre()));
        datos.addCell(celdaDato("Mascota", factura.getMascotaNombre()));
        datos.addCell(celdaDato("Correo del dueño", factura.getDuenoCorreo()));
        datos.addCell(celdaDato("Fecha de emisión", formatearFecha(factura.getFechaEmision())));
        datos.addCell(celdaDato("Ingreso", formatearFecha(factura.getFechaIngreso())));
        datos.addCell(celdaDato("Alta", formatearFecha(factura.getFechaAlta())));
        documento.add(datos);
        documento.add(new Paragraph(" "));
    }

    /** Muestra el detalle de los tratamientos cobrados. */
    private void agregarTratamientos(Document documento, FacturaDTO factura) throws DocumentException {
        documento.add(new Paragraph("Tratamientos facturados", FUENTE_SECCION));
        PdfPTable tabla = new PdfPTable(new float[] { 2f, 4f, 3f, 2f });
        tabla.setWidthPercentage(100f);
        tabla.addCell(celdaEncabezado("Fecha"));
        tabla.addCell(celdaEncabezado("Medicamento"));
        tabla.addCell(celdaEncabezado("Veterinario"));
        tabla.addCell(celdaEncabezado("Precio"));

        if (factura.getTratamientos().isEmpty()) {
            PdfPCell celdaVacia = new PdfPCell(new Phrase("Sin tratamientos registrados", FUENTE_NORMAL));
            celdaVacia.setColspan(4);
            tabla.addCell(celdaVacia);
        } else {
            for (TratamientoFacturableDTO tratamiento : factura.getTratamientos()) {
                tabla.addCell(celdaNormal(formatearFecha(tratamiento.getFecha())));
                tabla.addCell(celdaNormal(tratamiento.getMedicamento()));
                tabla.addCell(celdaNormal(tratamiento.getVeterinario()));
                tabla.addCell(celdaNormal(formatearMoneda(tratamiento.getPrecioUnitario())));
            }
        }
        documento.add(tabla);
        documento.add(new Paragraph(" "));
    }

    /** Muestra el resumen de estadía, tratamientos y total. */
    private void agregarResumen(Document documento, FacturaDTO factura) throws DocumentException {
        PdfPTable resumen = new PdfPTable(new float[] { 4f, 2f });
        resumen.setWidthPercentage(60f);
        resumen.setHorizontalAlignment(Element.ALIGN_RIGHT);
        resumen.addCell(celdaEncabezado("Concepto"));
        resumen.addCell(celdaEncabezado("Valor"));
        resumen.addCell(celdaNormal("Estadía (" + factura.getDiasEstadia() + " días x "
                + formatearMoneda(factura.getTarifaDiaria()) + ")"));
        resumen.addCell(celdaNormal(formatearMoneda(factura.getSubtotalEstadia())));
        resumen.addCell(celdaNormal("Tratamientos"));
        resumen.addCell(celdaNormal(formatearMoneda(factura.getSubtotalTratamientos())));
        resumen.addCell(celdaEncabezado("TOTAL"));
        resumen.addCell(celdaEncabezado(formatearMoneda(factura.getTotal())));
        documento.add(resumen);
    }

    /** Carga el logo local optimizado incluido en los recursos estáticos. */
    private Image obtenerLogo() {
        try (var flujo = new ClassPathResource(RUTA_LOGO).getInputStream()) {
            Image logo = Image.getInstance(flujo.readAllBytes());
            logo.scaleToFit(70f, 50f);
            return logo;
        } catch (IOException | BadElementException ex) {
            throw new IllegalStateException("No se pudo cargar el logo de Vetopia para el PDF.", ex);
        }
    }

    /** Arma una celda con etiqueta en negrita y valor en texto normal. */
    private PdfPCell celdaDato(String etiqueta, String valor) {
        PdfPCell celda = new PdfPCell();
        celda.setBorder(0);
        celda.addElement(new Paragraph(etiqueta, FUENTE_ENCABEZADO));
        celda.addElement(new Paragraph(valor == null ? "-" : valor, FUENTE_NORMAL));
        return celda;
    }

    private PdfPCell celdaEncabezado(String texto) {
        return new PdfPCell(new Phrase(texto, FUENTE_ENCABEZADO));
    }

    private PdfPCell celdaNormal(String texto) {
        return new PdfPCell(new Phrase(texto == null ? "-" : texto, FUENTE_NORMAL));
    }

    /** Formatea fechas en el estilo usado por la aplicación. */
    private String formatearFecha(LocalDate fecha) {
        return fecha == null ? "-" : fecha.format(FORMATO_FECHA);
    }

    /** Formatea enteros COP con separador de miles colombiano. */
    private String formatearMoneda(Long valor) {
        long cantidad = valor == null ? 0L : valor;
        return NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO")).format(cantidad) + " COP";
    }
}
