package com.vetopia.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.vetopia.entities.EstadoCobro;
import com.vetopia.entities.Factura;

/** Repositorio de facturas emitidas. */
public interface FacturaRepository extends JpaRepository<Factura, Long> {

    /** Lista las facturas de una mascota de la más reciente a la más antigua. */
    List<Factura> findByMascotaIdOrderByFechaEmisionDesc(Long mascotaId);

    /** Elimina las facturas de una mascota antes de borrar la mascota (AC19). */
    void deleteByMascotaId(Long mascotaId);

    /** Facturas de las mascotas de un dueño, para el portal del cliente. */
    @Query("SELECT f FROM Factura f WHERE f.mascota.dueno.id = :duenoId "
            + "ORDER BY f.fechaEmision DESC")
    List<Factura> findByMascotaDuenoIdOrderByFechaEmisionDesc(@Param("duenoId") Long duenoId);

    /** Cantidad de facturas reales en un estado de cobro; ignora las semilla demo. */
    @Query("SELECT COUNT(f) FROM Factura f "
            + "WHERE f.estadoCobro = :estadoCobro AND f.esDemo = false")
    long countByEstadoCobro(@Param("estadoCobro") EstadoCobro estadoCobro);

    /** Total pendiente real, usado en el panel administrativo; ignora las semilla demo. */
    @Query("SELECT COALESCE(SUM(f.total), 0L) FROM Factura f "
            + "WHERE f.estadoCobro = :estadoCobro AND f.esDemo = false")
    long sumTotalByEstadoCobro(@Param("estadoCobro") EstadoCobro estadoCobro);

    /**
     * Confirma el pago solo si la factura todavía no estaba pagada. Devuelve el
     * número de filas afectadas para resolver pagos simultáneos sin duplicarlos.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Factura f SET f.estadoCobro = :pagada, f.fechaPago = :fechaPago, "
            + "f.referenciaPago = :referencia, f.valorPagado = :valorPagado "
            + "WHERE f.id = :facturaId AND f.estadoCobro <> :pagada")
    int marcarPagada(@Param("facturaId") Long facturaId,
            @Param("pagada") EstadoCobro pagada,
            @Param("fechaPago") java.time.LocalDateTime fechaPago,
            @Param("referencia") String referencia,
            @Param("valorPagado") Long valorPagado);

    /** Facturas emitidas en un rango, usadas por el reporte de cobros. */
    List<Factura> findByFechaEmisionBetweenOrderByFechaEmisionDesc(
            java.time.LocalDate inicio, java.time.LocalDate fin);

    /** Suma de ingresos por estadía de las facturas emitidas en el rango. */
    @Query("SELECT COALESCE(SUM(f.subtotalEstadia), 0L) FROM Factura f "
            + "WHERE f.fechaEmision BETWEEN :inicio AND :fin")
    long sumSubtotalEstadiaEntre(@Param("inicio") java.time.LocalDate inicio,
            @Param("fin") java.time.LocalDate fin);

    /** Carga una factura junto con la mascota y su dueño para el PDF. */
    @Query("SELECT f FROM Factura f "
            + "JOIN FETCH f.mascota m "
            + "JOIN FETCH m.dueno "
            + "WHERE f.id = :id")
    Optional<Factura> findConDetallePorId(@Param("id") Long id);
}
