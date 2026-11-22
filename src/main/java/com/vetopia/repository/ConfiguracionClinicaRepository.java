package com.vetopia.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.vetopia.entities.ConfiguracionClinica;

/** Repositorio de la fila única de configuración de la clínica. */
public interface ConfiguracionClinicaRepository extends JpaRepository<ConfiguracionClinica, Long> {
}
