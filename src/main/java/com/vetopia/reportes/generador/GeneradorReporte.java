package com.vetopia.reportes.generador;

import com.vetopia.reportes.model.FormatoReporte;
import com.vetopia.reportes.model.ReporteTabular;

/**
 * Strategy: convierte un {@link ReporteTabular} a los bytes de un formato
 * concreto. Agregar un formato nuevo no obliga a tocar los constructores.
 */
public interface GeneradorReporte {

    FormatoReporte formato();

    byte[] generar(ReporteTabular reporte);
}
