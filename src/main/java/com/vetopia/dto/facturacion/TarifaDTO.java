package com.vetopia.dto.facturacion;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Tarifa diaria de hospitalización expresada en pesos colombianos enteros. */
@Getter
@AllArgsConstructor
public class TarifaDTO {

    /** Valor de la tarifa diaria. */
    private final Long tarifaDiaria;
}
