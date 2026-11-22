package com.vetopia.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Cuerpo de la petición que cambia el umbral mínimo de un medicamento. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ActualizarUmbralDTO {

    /** Nuevo número mínimo de unidades disponibles; debe ser mayor o igual a cero. */
    @NotNull(message = "El umbral mínimo es obligatorio.")
    @Min(value = 0, message = "El umbral mínimo debe ser mayor o igual a 0.")
    private Integer umbralMinimo;
}
