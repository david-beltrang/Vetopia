/** Modelos del flujo de cuenta de cobro y pago simulado. */

export type EstadoCobro = 'PENDIENTE' | 'ENVIADA' | 'PAGADA';

/** Cuenta de cobro que el cliente ve en su portal. */
export interface CuentaCobro {
  facturaId: number;
  mascotaId: number;
  mascotaNombre: string;
  duenoNombre: string | null;
  duenoCorreo: string | null;
  fechaEmision: string;
  total: number;
  estadoCobro: EstadoCobro;
  puedePagar: boolean;
  referenciaPago: string | null;
  fechaPago: string | null;
}

/** Respuesta del backend al confirmar el pago simulado. */
export interface ComprobantePago {
  referenciaPago: string;
  facturaId: number;
  total: number;
  fechaPago: string | null;
  mensaje: string;
}

/** Indicadores mostrados en el panel administrativo. */
export interface CobroResumen {
  pendientes: number;
  enviadas: number;
  pagadas: number;
  totalPendiente: number;
}
