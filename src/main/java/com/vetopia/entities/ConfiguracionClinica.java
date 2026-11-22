package com.vetopia.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Configuración global de la clínica. Se almacena en una única fila con id 1.
 * La tarifa se expresa en pesos colombianos enteros (Long).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "configuracion_clinica")
public class ConfiguracionClinica {

    /** Identificador fijo de la fila única de configuración. */
    @Id
    @Builder.Default
    private Long id = 1L;

    /** Tarifa diaria de hospitalización en COP. */
    @Builder.Default
    @PositiveOrZero
    @Column(nullable = false)
    private Long tarifaDiaria = 80000L;
}
