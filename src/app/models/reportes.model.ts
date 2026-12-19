/** Tipos compartidos por los componentes de exportación de reportes. */

/** Formatos soportados por los endpoints de reportes. */
export type FormatoReporte = 'pdf' | 'xlsx';

/** Rango opcional del reporte de ventas; por omisión se usa el mes actual. */
export interface PeriodoReporte {
  mes: number;
  anio: number;
}
