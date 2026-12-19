package com.vetopia.repository;

import java.util.List;
import java.time.LocalDate;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import com.vetopia.dto.ConsumoDrogaProjection;
import com.vetopia.entities.Tratamiento;


public interface TratamientoRepository extends JpaRepository<Tratamiento, Long> {

    // Devuelve los tratamientos (historial médico) de una mascota
    List<Tratamiento> findByMascotaId(Long mascotaId);

    // Devuelve los tratamientos asociados a un veterinario
    List<Tratamiento> findByVeterinarioId(Long veterinarioId);

    /** Tratamientos de un día con droga y veterinario cargados, para el correo diario. */
    @Query("SELECT t FROM Tratamiento t "
            + "LEFT JOIN FETCH t.droga "
            + "LEFT JOIN FETCH t.veterinario "
            + "WHERE t.mascota.id = :mascotaId AND t.fecha = :fecha "
            + "ORDER BY t.id ASC")
    List<Tratamiento> findDelDiaPorMascota(@Param("mascotaId") Long mascotaId,
            @Param("fecha") LocalDate fecha);

    // Tratamientos sin facturar de una mascota. JOIN FETCH evita N+1 al armar
    // la cuenta y el PDF, que necesitan el medicamento y el veterinario.
    @Query("SELECT t FROM Tratamiento t "
            + "LEFT JOIN FETCH t.droga "
            + "LEFT JOIN FETCH t.veterinario "
            + "WHERE t.mascota.id = :mascotaId AND t.factura IS NULL "
            + "ORDER BY t.fecha ASC, t.id ASC")
    List<Tratamiento> findNoFacturadosPorMascota(@Param("mascotaId") Long mascotaId);

    /** Devuelve los tratamientos ya asociados a una factura. */
    List<Tratamiento> findByFacturaIdOrderByFechaAsc(Long facturaId);

    long countByVeterinarioId(Long veterinarioId);

    
    // COALESCE evita devolver null cuando aún no existen tratamientos registrados.
    // Los importes son Long (pesos colombianos enteros) en toda la aplicación.
    @Query("SELECT COALESCE(SUM(t.droga.precioVenta), 0L) FROM Tratamiento t")
    long sumVentasAplicadas();

    @Query("SELECT COALESCE(SUM(t.droga.precioVenta - t.droga.precioCompra), 0L) FROM Tratamiento t")
    long sumGananciasAplicadas();

    /** Ventas en un rango, con la misma base del dashboard (precio de venta actual). */
    @Query("SELECT COALESCE(SUM(t.droga.precioVenta), 0L) FROM Tratamiento t "
            + "WHERE t.fecha BETWEEN :inicio AND :fin")
    long sumVentasEntre(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    /** Ganancias en un rango, con la misma base del dashboard. */
    @Query("SELECT COALESCE(SUM(t.droga.precioVenta - t.droga.precioCompra), 0L) FROM Tratamiento t "
            + "WHERE t.fecha BETWEEN :inicio AND :fin")
    long sumGananciasEntre(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    /** Historial clínico con droga, veterinario y factura cargados en una sola consulta. */
    @Query("SELECT t FROM Tratamiento t "
            + "LEFT JOIN FETCH t.droga "
            + "LEFT JOIN FETCH t.veterinario "
            + "LEFT JOIN FETCH t.factura "
            + "WHERE t.mascota.id = :mascotaId ORDER BY t.fecha ASC, t.id ASC")
    List<Tratamiento> findHistorialPorMascota(@Param("mascotaId") Long mascotaId);

    /** Detalle de ventas del rango, sin N+1 al proyectar mascota y medicamento. */
    @Query("SELECT t FROM Tratamiento t "
            + "LEFT JOIN FETCH t.mascota m "
            + "LEFT JOIN FETCH m.dueno "
            + "LEFT JOIN FETCH t.droga "
            + "LEFT JOIN FETCH t.veterinario "
            + "WHERE t.fecha BETWEEN :inicio AND :fin ORDER BY t.fecha ASC, t.id ASC")
    List<Tratamiento> findVentasEntre(@Param("inicio") LocalDate inicio,
            @Param("fin") LocalDate fin, Pageable pagina);

    /** Total de filas del detalle, usado para aplicar el límite del reporte. */
    @Query("SELECT COUNT(t) FROM Tratamiento t WHERE t.fecha BETWEEN :inicio AND :fin")
    long contarVentasEntre(@Param("inicio") LocalDate inicio, @Param("fin") LocalDate fin);

    /** Ventas y ganancias agrupadas por medicamento, en una sola consulta. */
    @Query("SELECT d.nombre, COUNT(t), COALESCE(SUM(t.droga.precioVenta), 0L), "
            + "COALESCE(SUM(t.droga.precioVenta - t.droga.precioCompra), 0L) "
            + "FROM Tratamiento t JOIN t.droga d "
            + "WHERE t.fecha BETWEEN :inicio AND :fin "
            + "GROUP BY d.id, d.nombre ORDER BY COUNT(t) DESC, d.nombre ASC")
    List<Object[]> ventasPorMedicamentoEntre(@Param("inicio") LocalDate inicio,
            @Param("fin") LocalDate fin);

    @Query("SELECT COUNT(t) FROM Tratamiento t WHERE t.fecha >= :inicio")
    long contarDesde(@Param("inicio") LocalDate inicio);

    // Una sola consulta agrupada evita el problema N+1 al calcular el consumo
    // de cada medicamento que aparece en las alertas de inventario.
    @Query("SELECT t.droga.id AS drogaId, COUNT(t) AS consumo "
            + "FROM Tratamiento t "
            + "WHERE t.fecha >= :inicio "
            + "GROUP BY t.droga.id")
    List<ConsumoDrogaProjection> contarPorDrogaDesde(@Param("inicio") LocalDate inicio);

    @Query("SELECT t.droga.nombre, COUNT(t) "
            + "FROM Tratamiento t "
            + "WHERE t.fecha >= :inicio "
            + "GROUP BY t.droga.id, t.droga.nombre "
            + "ORDER BY COUNT(t) DESC")
    List<Object[]> contarMedicamentosDesde(@Param("inicio") LocalDate inicio);

    @Query("SELECT t.droga.nombre, COUNT(t) "
            + "FROM Tratamiento t "
            + "GROUP BY t.droga.id, t.droga.nombre "
            + "ORDER BY COUNT(t) DESC")
    List<Object[]> contarTratamientosPorDroga();
}
