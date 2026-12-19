import { EstadoCobro } from './cobro.model';

/** Datos que viajan entre el frontend y los endpoints de facturación. */

/** Tarifa diaria de hospitalización en pesos colombianos enteros. */
export interface Tarifa {
  tarifaDiaria: number;
}

/** Detalle de un tratamiento cobrado en una cuenta o factura. */
export interface TratamientoFacturable {
  fecha: string;
  medicamento: string | null;
  veterinario: string | null;
  precioUnitario: number;
}

/** Cuenta parcial calculada en tiempo real, sin persistir. */
export interface Cuenta {
  mascotaId: number;
  fechaIngreso: string;
  fechaAlta: string;
  diasEstadia: number;
  tarifaDiaria: number;
  subtotalEstadia: number;
  subtotalTratamientos: number;
  total: number;
  tratamientos: TratamientoFacturable[];
}

/** Resumen de una factura para listados. */
export interface FacturaResumen {
  id: number;
  fechaEmision: string;
  diasEstadia: number;
  total: number;
  estadoCobro: EstadoCobro;
}

/** Detalle completo de una factura emitida. */
export interface Factura {
  id: number;
  mascotaId: number;
  mascotaNombre: string;
  duenoNombre: string | null;
  duenoCorreo: string | null;
  fechaIngreso: string;
  fechaAlta: string;
  fechaEmision: string;
  diasEstadia: number;
  tarifaDiaria: number;
  subtotalEstadia: number;
  subtotalTratamientos: number;
  total: number;
  tratamientos: TratamientoFacturable[];
  estadoCobro: EstadoCobro;
  referenciaPago: string | null;
  fechaPago: string | null;
}
