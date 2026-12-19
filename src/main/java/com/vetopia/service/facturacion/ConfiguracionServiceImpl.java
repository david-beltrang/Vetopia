package com.vetopia.service.facturacion;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.ConfiguracionClinica;
import com.vetopia.exception.ParametroInvalidoException;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.repository.ConfiguracionClinicaRepository;

/** Implementación de la configuración global de facturación. */
@Service
public class ConfiguracionServiceImpl implements ConfiguracionService {

    private static final Long ID_CONFIGURACION = 1L;

    @Autowired
    private ConfiguracionClinicaRepository configuracionRepository;

    @Override
    @Transactional(readOnly = true)
    public Long obtenerTarifaDiaria() {
        return obtenerConfiguracion().getTarifaDiaria();
    }

    @Override
    @Transactional
    public void actualizarTarifaDiaria(Long nuevaTarifa) {
        if (nuevaTarifa == null || nuevaTarifa < 0L) {
            throw new ParametroInvalidoException("La tarifa diaria debe ser mayor o igual a 0.");
        }
        ConfiguracionClinica configuracion = obtenerConfiguracion();
        configuracion.setTarifaDiaria(nuevaTarifa);
        configuracionRepository.save(configuracion);
    }

    /** La fila única debe existir; si no, el error es explícito para el administrador. */
    private ConfiguracionClinica obtenerConfiguracion() {
        return configuracionRepository.findById(ID_CONFIGURACION)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la configuración clínica con identificador 1."));
    }
}
