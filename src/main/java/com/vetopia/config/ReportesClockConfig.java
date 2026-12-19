package com.vetopia.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Reloj inyectable para los reportes; convive con la Fase 3 sin duplicar beans. */
@Configuration
public class ReportesClockConfig {

    /**
     * Bean con nombre propio para que los reportes sigan siendo deterministas
     * incluso si otra fase aporta un {@link Clock} distinto.
     */
    @Bean
    public Clock relojReportes(@Value("${app.zona-horaria:America/Bogota}") String zonaHoraria) {
        return Clock.system(ZoneId.of(zonaHoraria));
    }
}
