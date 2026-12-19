package com.vetopia.service.seguridad;

import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.Dueno;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.exception.AccesoDenegadoException;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.service.dueno.DuenoService;
import com.vetopia.service.mascota.MascotaService;

/**
 * Verificación de propiedad compartida por facturas y reportes. El personal
 * ve todas las mascotas; un cliente ({@code DUENO}) solo las suyas.
 */
@Service
public class AccesoMascotaService {

    private static final Set<String> PERSONAL = Set.of("ADMIN", "VETERINARIO");
    private static final String ROL_DUENO = "DUENO";

    @Autowired
    private DuenoService duenoService;

    @Autowired
    private MascotaService mascotaService;

    /** Valida el acceso del JWT actual a una mascota; {@code recurso} se usa en los mensajes. */
    @Transactional(readOnly = true)
    public void verificarAcceso(Long mascotaId, String recurso) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null || !autenticacion.isAuthenticated()) {
            throw new AccesoDenegadoException("Debe iniciar sesión para consultar " + recurso + ".");
        }
        Set<String> roles = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(java.util.stream.Collectors.toSet());
        if (roles.stream().anyMatch(PERSONAL::contains)) {
            return;
        }
        if (!roles.contains(ROL_DUENO)) {
            throw new AccesoDenegadoException("No tiene permiso para consultar " + recurso + ".");
        }

        Dueno dueno;
        try {
            dueno = duenoService.obtenerPorCorreo(autenticacion.getName());
        } catch (RecursoNoEncontradoException ex) {
            throw new AccesoDenegadoException("No se pudo verificar la propiedad de la mascota.", ex);
        }
        Mascota mascota = mascotaService.obtenerMascotaPorId(mascotaId);
        if (dueno == null || mascota.getDueno() == null
                || !mascota.getDueno().getId().equals(dueno.getId())) {
            throw new AccesoDenegadoException("La mascota no pertenece al cliente autenticado.");
        }
    }
}
