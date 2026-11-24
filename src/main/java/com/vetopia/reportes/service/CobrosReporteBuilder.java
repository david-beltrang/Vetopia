package com.vetopia.reportes.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.EstadoCobro;
import com.vetopia.entities.Factura;
import com.vetopia.reportes.model.ColumnaReporte;
import com.vetopia.reportes.model.Dato;
import com.vetopia.reportes.model.ReporteTabular;
import com.vetopia.reportes.model.SeccionReporte;
import com.vetopia.reportes.model.TipoColumna;
import com.vetopia.repository.FacturaRepository;

/** Construye el reporte mensual de cobros a partir de las facturas emitidas. */
@Component
public class CobrosReporteBuilder {

    private static final List<ColumnaReporte> COLUMNAS = List.of(
            new ColumnaReporte("Factura", TipoColumna.ENTERO),
            new ColumnaReporte("Mascota", TipoColumna.TEXTO),
            new ColumnaReporte("Dueño", TipoColumna.TEXTO),
            new ColumnaReporte("Fecha", TipoColumna.FECHA),
            new ColumnaReporte("Total", TipoColumna.MONEDA),
            new ColumnaReporte("Estado", TipoColumna.TEXTO),
            new ColumnaReporte("Referencia", TipoColumna.TEXTO));

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    @Qualifier("relojReportes")
    private Clock reloj;

    /** Construye el reporte del mes indicado. */
    @Transactional(readOnly = true)
    public ReporteTabular construir(int mes, int anio) {
        YearMonth periodo = YearMonth.of(anio, mes);
        LocalDate inicio = periodo.atDay(1);
        LocalDate fin = periodo.atEndOfMonth();
        List<Factura> facturas = facturaRepository
                .findByFechaEmisionBetweenOrderByFechaEmisionDesc(inicio, fin);

        long totalFacturado = facturas.stream().mapToLong(factura -> nuloACero(factura.getTotal())).sum();
        long totalPagado = facturas.stream()
                .filter(factura -> factura.getEstadoCobro() == EstadoCobro.PAGADA)
                .mapToLong(factura -> nuloACero(factura.getTotal()))
                .sum();
        long totalPendiente = facturas.stream()
                .filter(factura -> factura.getEstadoCobro() != EstadoCobro.PAGADA)
                .mapToLong(factura -> nuloACero(factura.getTotal()))
                .sum();

        List<List<Object>> filas = facturas.stream()
                .map(factura -> List.<Object>of(
                        factura.getId(),
                        texto(factura.getMascota() == null ? null : factura.getMascota().getNombre()),
                        texto(factura.getMascota() == null || factura.getMascota().getDueno() == null
                                ? null : factura.getMascota().getDueno().getNombre()),
                        factura.getFechaEmision(),
                        nuloACero(factura.getTotal()),
                        factura.getEstadoCobro().name(),
                        texto(factura.getReferenciaPago())))
                .toList();

        SeccionReporte detalle = filas.isEmpty()
                ? SeccionReporte.vacia("Detalle de cobros", COLUMNAS,
                        "No hay facturas emitidas en el mes seleccionado.")
                : SeccionReporte.de("Detalle de cobros", COLUMNAS, filas);

        return new ReporteTabular(
                "Reporte de cobros",
                String.format("Período: %02d/%d", mes, anio),
                List.of(
                        Dato.entero("Cantidad de facturas", facturas.size()),
                        Dato.moneda("Total facturado", totalFacturado),
                        Dato.moneda("Total pagado", totalPagado),
                        Dato.moneda("Total pendiente", totalPendiente)),
                List.of(detalle),
                LocalDateTime.now(reloj));
    }

    private long nuloACero(Long valor) {
        return valor == null ? 0L : valor;
    }

    private String texto(String valor) {
        return valor == null || valor.isBlank() ? "-" : valor;
    }
}
