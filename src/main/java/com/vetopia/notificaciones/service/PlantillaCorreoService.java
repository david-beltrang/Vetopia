package com.vetopia.notificaciones.service;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.vetopia.comun.formato.FormatoMoneda;
import com.vetopia.notificaciones.dto.ContextoCorreo;
import com.vetopia.notificaciones.model.TipoNotificacion;

/** Renderiza las versiones HTML y de texto de cada plantilla de correo. */
@Service
public class PlantillaCorreoService {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-CO"));

    @Autowired
    @Qualifier("emailTemplateEngine")
    private TemplateEngine plantillas;

    /** Contenido renderizado de un correo. */
    public record ContenidoCorreo(String html, String texto) {
    }

    /** Renderiza la plantilla correspondiente al tipo de notificación. */
    public ContenidoCorreo renderizar(String nombrePlantilla, Map<String, Object> variables) {
        Context contexto = new Context();
        variables.forEach(contexto::setVariable);
        String html = plantillas.process("html/" + nombrePlantilla, contexto);
        String texto = plantillas.process("texto/" + nombrePlantilla, contexto);
        return new ContenidoCorreo(html, texto);
    }

    /** Prepara las variables comunes y delega el renderizado en el motor dedicado. */
    public ContenidoCorreo renderizarContexto(ContextoCorreo contexto) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("nombreDueno", contexto.nombreDueno());
        variables.put("nombreMascota", contexto.nombreMascota());
        variables.put("especie", contexto.especie());
        variables.put("raza", contexto.raza());
        variables.put("edad", contexto.edadDescripcion());
        variables.put("peso", contexto.pesoKg());
        variables.put("enfermedad", contexto.enfermedad());
        variables.put("fechaIngreso", contexto.fechaIngreso() == null
                ? "No registrada" : FORMATO_FECHA.format(contexto.fechaIngreso()));
        variables.put("tratamientos", contexto.tratamientos());
        variables.put("diasEstadia", contexto.diasEstadia());
        variables.put("total", FormatoMoneda.cop(contexto.total()));
        variables.put("urlPortal", contexto.urlPortal());
        variables.put("etiquetaPortal", contexto.etiquetaPortal());
        variables.put("clinica", contexto.clinica());
        variables.put("nombreClinica", contexto.clinica().nombre());
        variables.put("direccionClinica", contexto.clinica().direccion());
        variables.put("telefonoClinica", contexto.clinica().telefono());
        variables.put("titulo", titulo(contexto.tipo(), contexto.nombreMascota()));
        variables.put("asunto", asunto(contexto.tipo(), contexto.nombreMascota(), contexto.clinica().nombre()));
        return renderizar(nombrePlantilla(contexto.tipo()), variables);
    }

    /** Nombre de archivo de la plantilla HTML y de texto para un tipo de evento. */
    public String nombrePlantilla(TipoNotificacion tipo) {
        return switch (tipo) {
            case MASCOTA_REGISTRADA -> "mascota-registrada";
            case TRATAMIENTO_APLICADO -> "tratamiento-aplicado";
            case MASCOTA_ALTA -> "mascota-alta";
        };
    }

    /** Asunto del correo, con el nombre de la mascota y de la clínica cuando aplica. */
    public String asunto(TipoNotificacion tipo, String nombreMascota, String nombreClinica) {
        return switch (tipo) {
            case MASCOTA_REGISTRADA -> "Recibimos a " + nombreMascota + " en " + nombreClinica;
            case TRATAMIENTO_APLICADO -> "Novedades del tratamiento de " + nombreMascota;
            case MASCOTA_ALTA -> nombreMascota + " está lista para ser recogida";
        };
    }

    /** Título mostrado dentro del cuerpo del mensaje. */
    private String titulo(TipoNotificacion tipo, String nombreMascota) {
        return switch (tipo) {
            case MASCOTA_REGISTRADA -> "Bienvenida a " + nombreMascota;
            case TRATAMIENTO_APLICADO -> "Avances de " + nombreMascota;
            case MASCOTA_ALTA -> "Alta de " + nombreMascota;
        };
    }
}
