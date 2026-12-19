package com.vetopia.notificaciones.config;

import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.spring6.SpringTemplateEngine;

/** Configura un motor Thymeleaf dedicado a los correos, separado de las vistas web. */
@Configuration
public class PlantillasCorreoConfig {

    /** Resuelve plantillas HTML y de texto bajo {@code templates/email/}. */
    @Bean(name = "emailTemplateEngine")
    public TemplateEngine emailTemplateEngine() {
        ClassLoaderTemplateResolver html = new ClassLoaderTemplateResolver();
        html.setPrefix("templates/email/");
        html.setSuffix(".html");
        html.setTemplateMode(TemplateMode.HTML);
        html.setCharacterEncoding("UTF-8");
        html.setResolvablePatterns(Set.of("html/*"));
        html.setOrder(1);

        ClassLoaderTemplateResolver texto = new ClassLoaderTemplateResolver();
        texto.setPrefix("templates/email/");
        texto.setSuffix(".txt");
        texto.setTemplateMode(TemplateMode.TEXT);
        texto.setCharacterEncoding("UTF-8");
        texto.setResolvablePatterns(Set.of("texto/*"));
        texto.setOrder(2);

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.addTemplateResolver(html);
        engine.addTemplateResolver(texto);
        return engine;
    }
}
