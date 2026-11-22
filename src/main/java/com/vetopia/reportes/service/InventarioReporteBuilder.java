package com.vetopia.reportes.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.Droga;
import com.vetopia.exception.ReporteDemasiadoGrandeException;
import com.vetopia.reportes.model.ColumnaReporte;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.model.SeccionReporte;
import com.vetopia.reportes.model.TipoColumna;
import com.vetopia.repository.DrogaRepository;
import com.vetopia.service.inventario.InventarioService;

/** Construye el inventario con los medicamentos bajo umbral al inicio y resaltados. */
@Component
public class InventarioReporteBuilder {

    private static final List<ColumnaReporte> COLUMNAS = List.of(
            new ColumnaReporte("Medicamento", TipoColumna.TEXTO),
            new ColumnaReporte("Precio compra", TipoColumna.MONEDA),
            new ColumnaReporte("Precio venta", TipoColumna.MONEDA),
            new ColumnaReporte("Disponibles", TipoColumna.ENTERO),
            new ColumnaReporte("Vendidas", TipoColumna.ENTERO),
            new ColumnaReporte("Umbral", TipoColumna.ENTERO),
            new ColumnaReporte("Estado", TipoColumna.TEXTO),
            new ColumnaReporte("Valor a costo", TipoColumna.MONEDA),
            new ColumnaReporte("Valor a venta", TipoColumna.MONEDA));

    @Autowired
    private DrogaRepository drogaRepository;

    @Autowired
    private InventarioService inventarioService;

    @Autowired
    @Qualifier("relojReportes")
    private Clock reloj;

    @Value("${app.reportes.max-filas:10000}")
    private int maxFilas;

    /** Reutiliza la lógica de alertas de la Fase 1 para decidir qué filas resaltar. */
    @Transactional(readOnly = true)
    public ReporteTabular construir() {
        List<Droga> drogas = new ArrayList<>(drogaRepository.findAll());
        if (drogas.size() > maxFilas) {
            throw new ReporteDemasiadoGrandeException();
        }
        Set<Long> bajoUmbral = new HashSet<>(
                inventarioService.obtenerAlertas().stream()
                        .map(alerta -> alerta.getMedicamentoId())
                        .toList());

        drogas.sort(Comparator
                .comparing((Droga droga) -> !bajoUmbral.contains(droga.getId()))
                .thenComparing(Droga::getNombre, Comparator.nullsLast(String::compareTo)));

        List<List<Object>> filas = new ArrayList<>();
        Set<Integer> resaltadas = new HashSet<>();
        long totalDisponibles = 0L;
        long totalVendidas = 0L;
        long totalCosto = 0L;
        long totalVenta = 0L;
        for (Droga droga : drogas) {
            long disponibles = droga.getUnidadesDisponibles() == null ? 0L : droga.getUnidadesDisponibles();
            long vendidas = droga.getUnidadesVendidas() == null ? 0L : droga.getUnidadesVendidas();
            long precioCompra = droga.getPrecioCompra() == null ? 0L : droga.getPrecioCompra();
            long precioVenta = droga.getPrecioVenta() == null ? 0L : droga.getPrecioVenta();
            if (bajoUmbral.contains(droga.getId())) {
                resaltadas.add(filas.size());
            }
            totalDisponibles += disponibles;
            totalVendidas += vendidas;
            totalCosto += disponibles * precioCompra;
            totalVenta += disponibles * precioVenta;
            filas.add(Arrays.asList(
                    droga.getNombre(), precioCompra, precioVenta, disponibles, vendidas,
                    droga.getUmbralMinimo() == null ? 0 : droga.getUmbralMinimo(),
                    bajoUmbral.contains(droga.getId()) ? "BAJO" : "OK",
                    disponibles * precioCompra, disponibles * precioVenta));
        }

        SeccionReporte seccion = filas.isEmpty()
                ? SeccionReporte.vacia("Inventario", COLUMNAS, "No hay medicamentos registrados.")
                : new SeccionReporte("Inventario", COLUMNAS, filas,
                        Arrays.asList("Total", null, null, totalDisponibles, totalVendidas,
                                null, null, totalCosto, totalVenta),
                        resaltadas, null);

        return new ReporteTabular(
                "Reporte de inventario",
                "Vetopia - Hospital Veterinario del Futuro",
                List.of(
                        Dato.texto("Generado", LocalDateTime.now(reloj).toLocalDate()),
                        Dato.entero("Medicamentos bajo umbral", bajoUmbral.size())),
                List.of(seccion),
                LocalDateTime.now(reloj));
    }
}
