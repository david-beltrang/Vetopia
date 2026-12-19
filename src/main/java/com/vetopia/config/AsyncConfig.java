package com.vetopia.config;

import java.util.concurrent.Executor;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.vetopia.notificaciones.config.ClinicaProperties;
import com.vetopia.notificaciones.config.MailProperties;

/** Habilita tareas asíncronas y programadas, y registra las propiedades de la fase 3. */
@Configuration
@EnableAsync
@EnableScheduling
@EnableConfigurationProperties({ MailProperties.class, ClinicaProperties.class })
public class AsyncConfig {

    /** Pool dedicado a correos: acotado para no agotar recursos si el SMTP se vuelve lento. */
    @Bean(name = "emailExecutor")
    public Executor emailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("email-");
        executor.initialize();
        return executor;
    }
}
