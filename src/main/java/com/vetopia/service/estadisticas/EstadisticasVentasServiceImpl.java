package com.vetopia.service.estadisticas;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.repository.TratamientoRepository;

/** Implementación única de los totales del dashboard y del reporte de ventas. */
@Service
public class EstadisticasVentasServiceImpl implements EstadisticasVentasService {

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Override
    @Transactional(readOnly = true)
    public long ventasTotales() {
        return tratamientoRepository.sumVentasAplicadas();
    }

    @Override
    @Transactional(readOnly = true)
    public long gananciasTotales() {
        return tratamientoRepository.sumGananciasAplicadas();
    }

    @Override
    @Transactional(readOnly = true)
    public long ventasEntre(LocalDate inicio, LocalDate fin) {
        return tratamientoRepository.sumVentasEntre(inicio, fin);
    }

    @Override
    @Transactional(readOnly = true)
    public long gananciasEntre(LocalDate inicio, LocalDate fin) {
        return tratamientoRepository.sumGananciasEntre(inicio, fin);
    }
}
