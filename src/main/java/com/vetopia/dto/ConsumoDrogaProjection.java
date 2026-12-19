package com.vetopia.dto;

/**
 * Proyección con el consumo de una droga en un periodo.
 * Se usa para traer en una sola consulta agrupada el número de tratamientos
 * aplicados por medicamento, sin cargar entidades completas.
 */
public interface ConsumoDrogaProjection {

    /** Identificador de la droga consumida. */
    Long getDrogaId();

    /** Número de tratamientos aplicados en el periodo. */
    long getConsumo();
}
