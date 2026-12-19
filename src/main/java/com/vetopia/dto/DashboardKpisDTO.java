package com.vetopia.dto;

public record DashboardKpisDTO(
        long totalMascotas,
        long mascotasEnTratamiento,
        long tratamientosUltimoMes,
        long ventasTotales,
        long gananciasTotales) {
}
