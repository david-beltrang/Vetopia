package com.vetopia.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthenticatedAuthorizationManager;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


@Configuration
@EnableWebSecurity
public class SecurityConfig {
    
    @Autowired 
    private JwtAuthEntryPoint jwtAuthEntryPoint;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .headers(headers -> headers.frameOptions(frame -> frame.disable()))
            .authorizeHttpRequests(requests -> requests
                .requestMatchers("/h2/**").permitAll()
                .requestMatchers("/dueno/login").permitAll()
                .requestMatchers("/veterinario/login").permitAll()
                .requestMatchers("/dueno/details").authenticated()
                .requestMatchers("/veterinario/details").authenticated()
                .requestMatchers("/auth/validate").authenticated()
                .requestMatchers(HttpMethod.POST, "/dueno").access(conTokenYRol("VETERINARIO"))
                .requestMatchers(HttpMethod.PUT, "/dueno/**").access(conTokenYRol("VETERINARIO"))
                .requestMatchers(HttpMethod.DELETE, "/dueno/**").access(conTokenYRol("VETERINARIO"))
                .requestMatchers(HttpMethod.POST, "/mascota").access(conTokenYRol("VETERINARIO"))
                .requestMatchers(HttpMethod.PUT, "/mascota/**").access(conTokenYRol("VETERINARIO"))
                .requestMatchers(HttpMethod.DELETE, "/mascota/**").access(conTokenYRol("VETERINARIO"))
                .requestMatchers(HttpMethod.POST, "/veterinario").access(conTokenYRol("ADMIN"))
                // Los endpoints nuevos de administración exigen JWT y autoridad ADMIN.
                .requestMatchers("/api/admin/**").access(conTokenYRol("ADMIN"))
                // El portal del cliente solo expone cuentas de cobro al rol DUENO.
                .requestMatchers("/api/cliente/**").access(conTokenYRol("DUENO"))
                // El reenvío de cuentas es una operación del personal veterinario.
                .requestMatchers(HttpMethod.POST, "/api/veterinario/**").access(conTokenYRol("VETERINARIO"))
                // La cuenta y el alta son operaciones del personal veterinario.
                .requestMatchers(HttpMethod.GET, "/api/mascotas/*/cuenta").access(conTokenYRol("VETERINARIO"))
                .requestMatchers(HttpMethod.POST, "/api/mascotas/*/alta").access(conTokenYRol("VETERINARIO"))
                // Las facturas requieren sesión; el servicio verifica que un cliente
                // solo consulte las facturas de sus propias mascotas.
                .requestMatchers("/api/mascotas/*/facturas").authenticated()
                .requestMatchers("/api/facturas/**").authenticated()
                // Reportes: el historial valida la propiedad en el servicio; ventas e
                // inventario solo son del administrador (Fase 4).
                .requestMatchers("/api/reportes/mascotas/*/historial").authenticated()
                .requestMatchers("/api/reportes/ventas/**").access(conTokenYRol("ADMIN"))
                .requestMatchers("/api/reportes/inventario/**").access(conTokenYRol("ADMIN"))
                .requestMatchers("/api/reportes/cobros").access(conTokenYRol("ADMIN"))
                .requestMatchers("/api/reportes/cobros/**").access(conTokenYRol("ADMIN"))
                .requestMatchers("/mascota/**").authenticated()
                .anyRequest().permitAll()
            )
            .exceptionHandling(exception -> exception.authenticationEntryPoint(jwtAuthEntryPoint));

            http.addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
        AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }

    @Bean
    public JWTAuthenticationFilter jwtAuthenticationFilter(){
        return new JWTAuthenticationFilter();
    }

    private AuthorizationManager<RequestAuthorizationContext> conTokenYRol(String rol) {
        return AuthorizationManagers.allOf(
            AuthenticatedAuthorizationManager.authenticated(),
            AuthorityAuthorizationManager.hasAuthority(rol)
        );
    }
}
