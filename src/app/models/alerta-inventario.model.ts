/** Alerta de inventario de un medicamento (droga) por debajo de su umbral mínimo. */
export interface AlertaInventario {
  medicamentoId: number;
  nombre: string;
  unidadesDisponibles: number;
  umbralMinimo: number;
  consumoUltimos30Dias: number;
  cantidadSugeridaReabastecer: number;
}

/** Cuerpo enviado al actualizar el umbral mínimo de un medicamento. */
export interface ActualizarUmbral {
  umbralMinimo: number;
}
