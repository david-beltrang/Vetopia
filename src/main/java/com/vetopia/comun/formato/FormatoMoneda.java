package com.vetopia.comun.formato;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Formato de moneda colombiana usado por correos, PDFs y reportes. Todos los
 * importes de Vetopia son {@code Long} (COP enteros), nunca decimales.
 */
public final class FormatoMoneda {

    private static final Locale COLOMBIA = new Locale("es", "CO");

    private FormatoMoneda() {
        // Utilidad estática: no se instancia.
    }

    /** Devuelve el importe como moneda COP sin decimales. */
    public static String cop(Long importe) {
        NumberFormat formato = NumberFormat.getCurrencyInstance(COLOMBIA);
        formato.setMaximumFractionDigits(0);
        formato.setMinimumFractionDigits(0);
        return formato.format(importe == null ? 0L : importe);
    }

    /**
     * Formato histórico del PDF de factura (Fase 2): número con separador de
     * miles colombiano y el sufijo literal "COP". Se conserva para no cambiar
     * el resultado visible de las facturas ya entregadas.
     */
    public static String copConSufijo(Long importe) {
        return NumberFormat.getNumberInstance(COLOMBIA).format(importe == null ? 0L : importe) + " COP";
    }
}
