package com.vetopia.repository;

import java.util.List;
import java.time.LocalDate;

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
