package com.vetopia.comun.formato;

/** Constantes visuales compartidas por los PDF y los Excel de Vetopia. */
public final class EstiloReporte {

    public static final String NOMBRE_CLINICA = "Vetopia - Hospital Veterinario del Futuro";
    public static final String RUTA_LOGO = "static/images/logo_Vetopia.png";

    /** Verde institucional usado en encabezados de tabla (equivalente a #006C52). */
    public static final int COLOR_PRIMARIO = 0x006C52;
    public static final int COLOR_PRIMARIO_CLARO = 0xE8FAF2;
    public static final int COLOR_RESALTADO = 0xFEE2E2;
    public static final int COLOR_TEXTO = 0x0F1512;
    public static final int COLOR_ALTERNADO = 0xF3F4F6;

    public static final int TAMANO_TITULO = 18;
    public static final int TAMANO_SECCION = 12;
    public static final int TAMANO_NORMAL = 10;
    public static final int TAMANO_ENCABEZADO = 9;

    public static final String FORMATO_FECHA = "dd/MM/yyyy";
    public static final String FORMATO_MONEDA_EXCEL = "\"$\"#,##0";
    public static final String FORMATO_ENTERO_EXCEL = "#,##0";
    public static final String FORMATO_FECHA_EXCEL = "dd/mm/yyyy";

    private EstiloReporte() {
        // Solo constantes.
    }
}
