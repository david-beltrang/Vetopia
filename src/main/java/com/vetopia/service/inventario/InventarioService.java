package com.vetopia.service.inventario;

import java.util.List;

import com.vetopia.dto.AlertaInventarioDTO;

/** Reglas de negocio de las alertas de inventario y de los umbrales mínimos. */
public interface InventarioService {

    /** Devuelve los medicamentos que están en o bajo su umbral mínimo. */
    List<AlertaInventarioDTO> obtenerAlertas();

    /** Actualiza el umbral mínimo de un medicamento existente. */
    void actualizarUmbral(Long medicamentoId, Integer nuevoUmbral);
}
