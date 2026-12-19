package com.vetopia.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vetopia.entities.Droga;

// Repositorio JPA de Droga
public interface DrogaRepository extends JpaRepository<Droga, Long> {

    /** Devuelve las drogas cuyas unidades disponibles están en o bajo su umbral. */
    @Query("SELECT d FROM Droga d "
            + "WHERE d.unidadesDisponibles <= d.umbralMinimo "
            + "ORDER BY d.unidadesDisponibles ASC, d.nombre ASC")
    List<Droga> findBajoUmbral();
}