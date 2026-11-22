package com.vetopia.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Resumen de un medicamento que requiere reabastecimiento. */
@Getter
@AllArgsConstructor
public class AlertaInventarioDTO {

    /** Identificador de la droga. */
    private final Long medicamentoId;
    /** Nombre comercial del medicamento. */
    private final String nombre;
    /** Unidades disponibles actuales. */
    private final Integer unidadesDisponibles;
    /** Umbral mínimo configurado. */
    private final Integer umbralMinimo;
    /** Tratamientos aplicados con este medicamento en los últimos 30 días. */
    private final long consumoUltimos30Dias;
    /** Unidades que conviene pedir para volver al consumo o al umbral mínimo. */
    private final long cantidadSugeridaReabastecer;
}
