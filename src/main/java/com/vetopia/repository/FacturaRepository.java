package com.vetopia.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.vetopia.entities.Factura;

/** Repositorio de facturas emitidas. */
public interface FacturaRepository extends JpaRepository<Factura, Long> {

    /** Lista las facturas de una mascota de la más reciente a la más antigua. */
    List<Factura> findByMascotaIdOrderByFechaEmisionDesc(Long mascotaId);

    /** Elimina las facturas de una mascota antes de borrar la mascota (AC19). */
    void deleteByMascotaId(Long mascotaId);

    /** Carga una factura junto con la mascota y su dueño para el PDF. */
    @Query("SELECT f FROM Factura f "
            + "JOIN FETCH f.mascota m "
            + "JOIN FETCH m.dueno "
            + "WHERE f.id = :id")
    Optional<Factura> findConDetallePorId(@Param("id") Long id);
}
