package com.vetopia.dto;

import java.util.List;

/**
 * Envoltorio simple de una página para los endpoints REST. Evita exponer la
 * implementación de Spring Data en la respuesta JSON.
 *
 * @param <T> tipo de elemento devuelto
 */
public record PaginaDTO<T>(List<T> contenido, int pagina, int tamano, long totalElementos, int totalPaginas) {
}
