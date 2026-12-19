package com.vetopia.dto.facturacion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cuerpo de la petición que cambia la tarifa diaria de la clínica. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ActualizarTarifaDTO {

    /** Nueva tarifa diaria; debe ser mayor o igual a cero. */
    @NotNull(message = "La tarifa diaria es obligatoria.")
    @PositiveOrZero(message = "La tarifa diaria debe ser mayor o igual a 0.")
    private Long tarifaDiaria;
}
