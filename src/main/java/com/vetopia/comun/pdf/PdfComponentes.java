package com.vetopia.comun.pdf;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.core.io.ClassPathResource;

import com.lowagie.text.BadElementException;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.vetopia.comun.formato.EstiloReporte;
import com.vetopia.comun.formato.FormatoMoneda;
import com.vetopia.reportes.model.ColumnaReporte;
import com.vetopia.reportes.model.TipoColumna;

/** Bloques visuales compartidos entre el PDF de facturas y los reportes. */
public final class PdfComponentes {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern(EstiloReporte.FORMATO_FECHA,
            Locale.forLanguageTag("es-CO"));
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm",
            Locale.forLanguageTag("es-CO"));

    public static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD,
            EstiloReporte.TAMANO_TITULO);
    public static final Font SECCION = FontFactory.getFont(FontFactory.HELVETICA_BOLD,
            EstiloReporte.TAMANO_SECCION);
    public static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA,
            EstiloReporte.TAMANO_NORMAL);
    public static final Font ENCABEZADO = FontFactory.getFont(FontFactory.HELVETICA_BOLD,
            EstiloReporte.TAMANO_ENCABEZADO, java.awt.Color.WHITE);
    public static final Font ENCABEZADO_DATOS = FontFactory.getFont(FontFactory.HELVETICA_BOLD,
            EstiloReporte.TAMANO_NORMAL);

    private PdfComponentes() {
        // Solo componentes estáticos.
    }

    /** Carga el logo institucional incluido en los recursos. */
    public static Image logo() {
        try (var flujo = new ClassPathResource(EstiloReporte.RUTA_LOGO).getInputStream()) {
            Image logo = Image.getInstance(flujo.readAllBytes());
            logo.scaleToFit(70f, 50f);
            return logo;
        } catch (IOException | BadElementException ex) {
            throw new IllegalStateException("No se pudo cargar el logo de Vetopia para el PDF.", ex);
        }
    }

    /** Encabezado con logo, nombre de la clínica, título y subtítulo. */
    public static PdfPTable cabecera(String titulo, String subtitulo) throws DocumentException {
        PdfPTable cabecera = new PdfPTable(new float[] { 1f, 4f });
        cabecera.setWidthPercentage(100f);

        PdfPCell celdaLogo = new PdfPCell(logo());
        celdaLogo.setBorder(0);
        celdaLogo.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cabecera.addCell(celdaLogo);

        PdfPCell celdaTitulo = new PdfPCell();
        celdaTitulo.setBorder(0);
        celdaTitulo.addElement(new com.lowagie.text.Paragraph(seguro(titulo), TITULO));
        if (subtitulo != null && !subtitulo.isBlank()) {
            celdaTitulo.addElement(new com.lowagie.text.Paragraph(seguro(subtitulo), NORMAL));
        }
        celdaTitulo.addElement(new com.lowagie.text.Paragraph(EstiloReporte.NOMBRE_CLINICA, NORMAL));
        cabecera.addCell(celdaTitulo);
        return cabecera;
    }

    /** Configura el pie de página con "Página X de Y" y la fecha de generación. */
    public static void configurarPie(PdfWriter escritor, LocalDateTime generado) {
        escritor.setPageEvent(new PiePaginaEvento(generado));
    }

    /** Crea la fila de encabezado de una tabla, repetida en cada página. */
    public static PdfPTable tabla(List<ColumnaReporte> columnas, List<Float> anchos) throws DocumentException {
        PdfPTable tabla;
        if (anchos == null) {
            tabla = new PdfPTable(columnas.size());
        } else {
            float[] medidas = new float[anchos.size()];
            for (int i = 0; i < anchos.size(); i++) {
                medidas[i] = anchos.get(i);
            }
            tabla = new PdfPTable(medidas);
        }
        tabla.setWidthPercentage(100f);
        tabla.setHeaderRows(1);
        for (ColumnaReporte columna : columnas) {
            PdfPCell celda = new PdfPCell(new Phrase(seguro(columna.encabezado()), ENCABEZADO));
            celda.setBackgroundColor(new java.awt.Color(EstiloReporte.COLOR_PRIMARIO));
            celda.setPadding(5f);
            tabla.addCell(celda);
        }
        return tabla;
    }

    /** Agrega una fila con estilo alternado, alineación numérica y resaltado opcional. */
    public static void agregarFila(PdfPTable tabla, List<Object> valores, List<ColumnaReporte> columnas,
            int numeroFila, boolean resaltada, boolean total) {
        for (int i = 0; i < valores.size(); i++) {
            ColumnaReporte columna = columnas.get(i);
            Font fuente = total ? ENCABEZADO : NORMAL;
            PdfPCell celda = new PdfPCell(new Phrase(formatear(valores.get(i), columna.tipo()), fuente));
            celda.setBorder(Rectangle.BOTTOM);
            celda.setPadding(4f);
            celda.setHorizontalAlignment(alineacion(columna.tipo()));
            if (resaltada) {
                celda.setBackgroundColor(new java.awt.Color(EstiloReporte.COLOR_RESALTADO));
            } else if (total) {
                celda.setBackgroundColor(new java.awt.Color(EstiloReporte.COLOR_PRIMARIO_CLARO));
            } else if (numeroFila % 2 == 0) {
                celda.setBackgroundColor(new java.awt.Color(EstiloReporte.COLOR_ALTERNADO));
            }
            tabla.addCell(celda);
        }
    }

    /** Reemplaza caracteres fuera de Latin-1/cp1252 (por ejemplo emojis). */
    public static String seguro(String texto) {
        if (texto == null) {
            return "-";
        }
        return texto.replaceAll("[^\\x20-\\x7E\\u00A0-\\u00FF]", "?");
    }

    /** Formatea un valor según el tipo de columna; nunca expone {@code null}. */
    public static String formatear(Object valor, TipoColumna tipo) {
        if (valor == null) {
            return "-";
        }
        return switch (tipo) {
            case MONEDA -> FormatoMoneda.cop(((Number) valor).longValue());
            case ENTERO -> java.text.NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"))
                    .format(((Number) valor).longValue());
            case FECHA -> valor instanceof LocalDate fecha ? fecha.format(FECHA) : seguro(valor.toString());
            case TEXTO -> seguro(valor.toString());
        };
    }

    private static int alineacion(TipoColumna tipo) {
        return tipo == TipoColumna.MONEDA || tipo == TipoColumna.ENTERO
                ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT;
    }

    /** Evento de OpenPDF que escribe el pie en cada página. */
    private static final class PiePaginaEvento extends PdfPageEventHelper {

        private final LocalDateTime generado;
        private PdfTemplate total;
        private BaseFont fuente;

        private PiePaginaEvento(LocalDateTime generado) {
            this.generado = generado;
        }

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            try {
                total = writer.getDirectContent().createTemplate(30f, 16f);
                fuente = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, false);
            } catch (IOException | DocumentException ex) {
                throw new IllegalStateException("No se pudo preparar el pie del PDF.", ex);
            }
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte lienzo = writer.getDirectContent();
            colocarTexto(lienzo, EstiloReporte.NOMBRE_CLINICA,
                    document.left(), document.bottom() - 12, Element.ALIGN_LEFT);
            colocarTexto(lienzo, "Generado: " + generado.format(FECHA_HORA),
                    document.left(), document.bottom() - 24, Element.ALIGN_LEFT);
            colocarTexto(lienzo, "Página " + writer.getPageNumber() + " de ",
                    document.right() - 90, document.bottom() - 12, Element.ALIGN_RIGHT);
            lienzo.addTemplate(total, document.right() - 22, document.bottom() - 15);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            total.beginText();
            total.setFontAndSize(fuente, 8);
            total.setTextMatrix(0, 2);
            total.showText(String.valueOf(writer.getPageNumber() - 1));
            total.endText();
        }

        private void colocarTexto(PdfContentByte lienzo, String texto,
                float x, float y, int alineacion) {
            ColumnText.showTextAligned(lienzo, alineacion,
                    new Phrase(seguro(texto), NORMAL), x, y, 0);
        }
    }
}
