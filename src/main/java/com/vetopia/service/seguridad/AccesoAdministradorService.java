package com.vetopia.service.seguridad;

import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import com.vetopia.exception.AccesoDenegadoException;

/**
 * Comprobación de rol para los reportes administrativos. Complementa la regla
 * de {@code SecurityConfig} para que el servicio también sea seguro si se
 * invoca desde otro controlador.
 */
@Service
public class AccesoAdministradorService {

    private static final String ROL_ADMIN = "ADMIN";

    /** Exige el rol ADMIN en el JWT actual; de lo contrario responde 403. */
    public void verificarAdmin() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        boolean admin = autenticacion != null && autenticacion.isAuthenticated()
                && autenticacion.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toSet())
                        .contains(ROL_ADMIN);
        if (!admin) {
            throw new AccesoDenegadoException("Solo el administrador puede consultar este reporte.");
        }
    }
}
