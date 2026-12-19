package com.vetopia.reportes.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.Tratamiento;
import com.vetopia.exception.ReporteDemasiadoGrandeException;
import com.vetopia.reportes.model.ColumnaReporte;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.model.SeccionReporte;
import com.vetopia.reportes.model.TipoColumna;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.TratamientoRepository;
import com.vetopia.service.estadisticas.EstadisticasVentasService;

/** Construye el reporte mensual de ventas con los totales del dashboard. */
@Component
public class VentasReporteBuilder {

    private static final List<ColumnaReporte> COLUMNAS_MEDICAMENTO = List.of(
            new ColumnaReporte("Medicamento", TipoColumna.TEXTO),
            new ColumnaReporte("Unidades", TipoColumna.ENTERO),
            new ColumnaReporte("Ventas", TipoColumna.MONEDA),
            new ColumnaReporte("Costo", TipoColumna.MONEDA),
            new ColumnaReporte("Ganancia", TipoColumna.MONEDA));

    private static final List<ColumnaReporte> COLUMNAS_TOP = List.of(
            new ColumnaReporte("Puesto", TipoColumna.ENTERO),
            new ColumnaReporte("Medicamento", TipoColumna.TEXTO),
            new ColumnaReporte("Unidades", TipoColumna.ENTERO));

    private static final List<ColumnaReporte> COLUMNAS_DETALLE = List.of(
            new ColumnaReporte("Fecha", TipoColumna.FECHA),
            new ColumnaReporte("Mascota", TipoColumna.TEXTO),
            new ColumnaReporte("Medicamento", TipoColumna.TEXTO),
            new ColumnaReporte("Veterinario", TipoColumna.TEXTO),
            new ColumnaReporte("Precio", TipoColumna.MONEDA));

    @Autowired
    private TratamientoRepository tratamientoRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    private EstadisticasVentasService estadisticasVentasService;

    @Autowired
    @Qualifier("relojReportes")
    private Clock reloj;

    @Value("${app.reportes.max-filas:10000}")
    private int maxFilas;

    /** Construye el reporte para el mes indicado. */
    @Transactional(readOnly = true)
    public ReporteTabular construir(int mes, int anio) {
        YearMonth periodo = YearMonth.of(anio, mes);
        LocalDate inicio = periodo.atDay(1);
        LocalDate fin = periodo.atEndOfMonth();

        long filasDetalle = tratamientoRepository.contarVentasEntre(inicio, fin);
        if (filasDetalle > maxFilas) {
            throw new ReporteDemasiadoGrandeException();
        }

        List<Object[]> agrupados = tratamientoRepository.ventasPorMedicamentoEntre(inicio, fin);
        long unidades = 0L;
        long ventas = estadisticasVentasService.ventasEntre(inicio, fin);
        long ganancia = estadisticasVentasService.gananciasEntre(inicio, fin);
        long ingresoEstadia = facturaRepository.sumSubtotalEstadiaEntre(inicio, fin);

        List<List<Object>> filasMedicamento = new ArrayList<>();
        for (Object[] fila : agrupados) {
            long cantidad = numero(fila[1]);
            long venta = numero(fila[2]);
            long utilidad = numero(fila[3]);
            unidades += cantidad;
            filasMedicamento.add(List.of(texto(fila[0]), cantidad, venta, venta - utilidad, utilidad));
        }
        List<Object> totalesMedicamento = filasMedicamento.isEmpty() ? null
                : List.of("Total", unidades, ventas, ventas - ganancia, ganancia);

        List<List<Object>> filasTop = new ArrayList<>();
        for (int indice = 0; indice < Math.min(3, agrupados.size()); indice++) {
            Object[] fila = agrupados.get(indice);
            filasTop.add(List.of(indice + 1L, texto(fila[0]), numero(fila[1])));
        }

        List<Tratamiento> detalle = tratamientoRepository.findVentasEntre(inicio, fin,
                PageRequest.of(0, Math.max(1, maxFilas)));
        List<List<Object>> filasDetalleTabla = detalle.stream()
                .map(tratamiento -> List.<Object>of(
                        tratamiento.getFecha(),
                        tratamiento.getMascota() == null ? "-" : tratamiento.getMascota().getNombre(),
                        tratamiento.getDroga() == null ? "-" : tratamiento.getDroga().getNombre(),
                        tratamiento.getVeterinario() == null ? "No asignado" : tratamiento.getVeterinario().getNombre(),
                        tratamiento.getPrecioUnitario() == null ? 0L : tratamiento.getPrecioUnitario()))
                .toList();

        SeccionReporte porMedicamento = filasMedicamento.isEmpty()
                ? SeccionReporte.vacia("Por medicamento", COLUMNAS_MEDICAMENTO,
                        "No hay ventas de medicamentos en el mes seleccionado.")
                : new SeccionReporte("Por medicamento", COLUMNAS_MEDICAMENTO, filasMedicamento,
                        totalesMedicamento, java.util.Set.of(), null);
        SeccionReporte top = filasTop.isEmpty()
                ? SeccionReporte.vacia("Top 3 por unidades vendidas", COLUMNAS_TOP,
                        "No hay tratamientos en el mes seleccionado.")
                : SeccionReporte.de("Top 3 por unidades vendidas", COLUMNAS_TOP, filasTop);
        SeccionReporte detalleSeccion = filasDetalleTabla.isEmpty()
                ? SeccionReporte.vacia("Detalle de tratamientos", COLUMNAS_DETALLE,
                        "No hay tratamientos en el mes seleccionado.")
                : SeccionReporte.de("Detalle de tratamientos", COLUMNAS_DETALLE, filasDetalleTabla);

        return new ReporteTabular(
                "Reporte de ventas",
                String.format("Período: %02d/%d", mes, anio),
                List.of(
                        Dato.entero("N.º de tratamientos", filasDetalle),
                        Dato.moneda("Ventas por medicamentos", ventas),
                        Dato.moneda("Costo", ventas - ganancia),
                        Dato.moneda("Ganancia", ganancia),
                        Dato.moneda("Ingresos por estadía", ingresoEstadia),
                        Dato.moneda("Total facturado", ventas + ingresoEstadia)),
                List.of(porMedicamento, top, detalleSeccion),
                LocalDateTime.now(reloj));
    }

    private long numero(Object valor) {
        return valor instanceof Number numero ? numero.longValue() : 0L;
    }

    private String texto(Object valor) {
        return valor == null ? "-" : valor.toString();
    }
}
