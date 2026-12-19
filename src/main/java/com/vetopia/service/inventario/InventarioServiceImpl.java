package com.vetopia.service.inventario;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.dto.AlertaInventarioDTO;
import com.vetopia.dto.ConsumoDrogaProjection;
import com.vetopia.entities.Droga;
import com.vetopia.exception.ParametroInvalidoException;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.service.droga.DrogaService;

/** Implementación del servicio de alertas de inventario. */
@Service
public class InventarioServiceImpl implements InventarioService {

    private static final int DIAS_CONSUMO = 30;

    @Autowired
    private DrogaRepository drogaRepository;

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Autowired
    private DrogaService drogaService;

    @Override
    @Transactional(readOnly = true)
    public List<AlertaInventarioDTO> obtenerAlertas() {
        LocalDate desde = LocalDate.now().minusDays(DIAS_CONSUMO);
        Map<Long, Long> consumoPorDroga = tratamientoRepository.contarPorDrogaDesde(desde).stream()
                .collect(Collectors.toMap(
                        ConsumoDrogaProjection::getDrogaId,
                        ConsumoDrogaProjection::getConsumo,
                        (consumoAnterior, consumoActual) -> consumoAnterior));

        return drogaRepository.findBajoUmbral().stream()
                .map(droga -> construirAlerta(droga, consumoPorDroga))
                .toList();
    }

    @Override
    @Transactional
    public void actualizarUmbral(Long medicamentoId, Integer nuevoUmbral) {
        if (nuevoUmbral == null || nuevoUmbral < 0) {
            throw new ParametroInvalidoException("El umbral mínimo debe ser mayor o igual a 0.");
        }
        Droga droga = drogaService.obtenerDrogaPorId(medicamentoId);
        droga.setUmbralMinimo(nuevoUmbral);
        drogaRepository.save(droga);
    }

    /** Aplica la fórmula de reabastecimiento documentada en el plan de Fase 1. */
    private AlertaInventarioDTO construirAlerta(Droga droga, Map<Long, Long> consumoPorDroga) {
        long consumo = consumoPorDroga.getOrDefault(droga.getId(), 0L);
        int disponibles = droga.getUnidadesDisponibles();
        int umbral = droga.getUmbralMinimo();

        // Se sugiere cubrir el consumo de 30 días; si ese cálculo no pide
        // unidades, se repone lo mínimo para volver al umbral configurado.
        long sugerido = Math.max(0L, consumo - disponibles);
        if (sugerido == 0L) {
            sugerido = Math.max(0L, (long) umbral - disponibles);
        }

        return new AlertaInventarioDTO(
                droga.getId(),
                droga.getNombre(),
                disponibles,
                umbral,
                consumo,
                sugerido);
    }
}
