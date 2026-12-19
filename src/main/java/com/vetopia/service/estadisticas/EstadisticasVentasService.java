package com.vetopia.service.estadisticas;

import java.time.LocalDate;

/** Totalizadores de ventas compartidos por el dashboard y los reportes. */
public interface EstadisticasVentasService {

    long ventasTotales();

    long gananciasTotales();

    long ventasEntre(LocalDate inicio, LocalDate fin);

    long gananciasEntre(LocalDate inicio, LocalDate fin);
}
