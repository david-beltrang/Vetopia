package com.vetopia.notificaciones.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.vetopia.dto.PaginaDTO;
import com.vetopia.dto.facturacion.FacturaDTO;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.exception.ReglaNegocioException;
import com.vetopia.notificaciones.config.MailProperties;
import com.vetopia.notificaciones.dto.AdjuntoCorreo;
import com.vetopia.notificaciones.dto.ContextoCorreo;
import com.vetopia.notificaciones.dto.MensajeCorreo;
import com.vetopia.notificaciones.dto.NotificacionDTO;
import com.vetopia.notificaciones.model.EstadoNotificacion;
import com.vetopia.notificaciones.model.NotificacionEmail;
import com.vetopia.notificaciones.model.TipoNotificacion;
import com.vetopia.notificaciones.repository.NotificacionEmailRepository;
import com.vetopia.pdf.FacturaPdfGenerator;
import com.vetopia.service.facturacion.FacturacionService;

/**
 * Orquesta el registro y envío de correos. No es transaccional a nivel de clase:
 * cada cambio de estado se guarda en una transacción corta, nunca dentro del
 * envío SMTP ( patrón Observer + Strategy de plantillas).
 */
@Service
public class NotificacionService {

    private static final List<EstadoNotificacion> ESTADOS_NO_DIFICULTAN_REENVIO =
            List.of(EstadoNotificacion.FALLIDO, EstadoNotificacion.OMITIDO);

    @Autowired
    private NotificacionEmailRepository notificacionRepository;

    @Autowired
    private ContextoCorreoService contextoService;

    @Autowired
    private PlantillaCorreoService plantillaService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private FacturacionService facturacionService;

    @Autowired
    private FacturaPdfGenerator facturaPdfGenerator;

    @Autowired
    private MailProperties mailProperties;

    @Autowired
    private Clock relojAplicacion;

    @Autowired
    private PlatformTransactionManager transactionManager;

    /** Notifica el ingreso de una mascota recién registrada. */
    public void notificarMascotaRegistrada(Long mascotaId) {
        procesar(TipoNotificacion.MASCOTA_REGISTRADA, mascotaId, null);
    }

    /** Notifica los tratamientos aplicados hoy, como máximo un correo por día. */
    public void notificarTratamientoAplicado(Long mascotaId, Long tratamientoId) {
        if (yaSeNotificoTratamientoHoy(mascotaId)) {
            return;
        }
        procesar(TipoNotificacion.TRATAMIENTO_APLICADO, mascotaId, tratamientoId);
    }

    /** Notifica el alta y adjunta la factura en PDF. */
    public void notificarAlta(Long mascotaId, Long facturaId) {
        procesar(TipoNotificacion.MASCOTA_ALTA, mascotaId, facturaId);
    }

    /** Flujo común: contexto, validación, registro PENDIENTE, envío y cierre de estado. */
    private void procesar(TipoNotificacion tipo, Long mascotaId, Long referenciaId) {
        ContextoCorreo contexto;
        try {
            contexto = cargarContexto(tipo, mascotaId, referenciaId);
        } catch (RecursoNoEncontradoException ex) {
            registrarSinContexto(tipo, mascotaId, referenciaId);
            return;
        }

        if (!emailService.esCorreoValido(contexto.correoDueno())) {
            registrar(contexto, EstadoNotificacion.OMITIDO, "Dueño sin correo válido", 0, referenciaId);
            return;
        }

        NotificacionEmail notificacion = registrar(contexto, EstadoNotificacion.PENDIENTE, null, 0, referenciaId);
        enviarYActualizar(notificacion, contexto);
    }

    /** Lista la bitácora con filtros opcionales y tamaño máximo de página. */
    public PaginaDTO<NotificacionDTO> listar(int pagina, int tamano,
            EstadoNotificacion estado, TipoNotificacion tipo) {
        int paginaSegura = Math.max(0, pagina);
        int tamanoSeguro = Math.min(100, Math.max(1, tamano));
        Sort orden = Sort.by("fechaCreacion").descending().and(Sort.by("id").descending());
        Page<NotificacionEmail> resultados = notificacionRepository.buscarConFiltros(
                estado, tipo, PageRequest.of(paginaSegura, tamanoSeguro, orden));
        return new PaginaDTO<>(resultados.getContent().stream().map(this::mapear).toList(),
                resultados.getNumber(), resultados.getSize(), resultados.getTotalElements(),
                resultados.getTotalPages());
    }

    /** Reintenta y devuelve el estado actual en forma de DTO. */
    public NotificacionDTO reintentarComoDTO(Long notificacionId) {
        return mapear(reintentar(notificacionId));
    }

    /** Reintenta una notificación fallida regenerando el mensaje desde sus ids. */
    public NotificacionEmail reintentar(Long notificacionId) {
        NotificacionEmail notificacion = notificacionRepository.findById(notificacionId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la notificación con identificador " + notificacionId + "."));
        if (notificacion.getEstado() != EstadoNotificacion.FALLIDO
                || notificacion.getIntentos() >= mailProperties.maxIntentos()) {
            throw new ReglaNegocioException("La notificación no se puede reintentar.");
        }

        ContextoCorreo contexto;
        try {
            contexto = cargarContexto(notificacion.getTipo(), notificacion.getMascotaId(),
                    notificacion.getReferenciaId());
        } catch (RecursoNoEncontradoException ex) {
            return guardarEstado(notificacion, EstadoNotificacion.OMITIDO,
                    "La mascota ya no existe", notificacion.getIntentos());
        }

        notificacion.setIntentos(notificacion.getIntentos() + 1);
        notificacion = guardar(notificacion);
        return enviarYActualizar(notificacion, contexto);
    }

    /** Carga el contexto según el tipo de evento. */
    private ContextoCorreo cargarContexto(TipoNotificacion tipo, Long mascotaId, Long referenciaId) {
        return switch (tipo) {
            case MASCOTA_REGISTRADA -> contextoService.contextoMascotaRegistrada(mascotaId);
            case TRATAMIENTO_APLICADO -> contextoService.contextoTratamientosDelDia(mascotaId);
            case MASCOTA_ALTA -> contextoService.contextoAlta(mascotaId, referenciaId);
        };
    }

    /** Envía el mensaje y cierra la notificación como ENVIADO o FALLIDO. */
    private NotificacionEmail enviarYActualizar(NotificacionEmail notificacion, ContextoCorreo contexto) {
        try {
            MensajeCorreo mensaje = construirMensaje(notificacion.getTipo(), contexto,
                    notificacion.getReferenciaId());
            emailService.enviar(mensaje);
            notificacion.setFechaEnvio(LocalDateTime.now(relojAplicacion));
            return guardarEstado(notificacion, EstadoNotificacion.ENVIADO, null,
                    Math.max(1, notificacion.getIntentos()));
        } catch (Exception ex) {
            // Un fallo SMTP no afecta al negocio: queda registrado para reintentar.
            return guardarEstado(notificacion, EstadoNotificacion.FALLIDO,
                    "No se pudo enviar el correo (" + ex.getClass().getSimpleName() + ").",
                    Math.max(1, notificacion.getIntentos()));
        }
    }

    /** Crea el mensaje, incluido el PDF adjunto en el correo de alta. */
    private MensajeCorreo construirMensaje(TipoNotificacion tipo, ContextoCorreo contexto,
            Long referenciaId) {
        PlantillaCorreoService.ContenidoCorreo contenido = plantillaService.renderizarContexto(contexto);
        String asunto = plantillaService.asunto(tipo, contexto.nombreMascota(), contexto.clinica().nombre());
        List<AdjuntoCorreo> adjuntos = List.of();
        if (tipo == TipoNotificacion.MASCOTA_ALTA && referenciaId != null) {
            FacturaDTO factura = facturacionService.obtenerFacturaInterna(referenciaId);
            byte[] pdf = facturaPdfGenerator.generar(factura);
            adjuntos = List.of(new AdjuntoCorreo("factura-" + referenciaId + ".pdf", pdf, "application/pdf"));
        }
        return new MensajeCorreo(contexto.correoDueno(), asunto, contenido.html(), contenido.texto(), adjuntos);
    }

    /** Guarda una notificación nueva con el estado indicado. */
    private NotificacionEmail registrar(ContextoCorreo contexto, EstadoNotificacion estado,
            String mensajeError, int intentos, Long referenciaId) {
        NotificacionEmail notificacion = NotificacionEmail.builder()
                .tipo(contexto.tipo())
                .estado(estado)
                .destinatario(contexto.correoDueno())
                .asunto(plantillaService.asunto(contexto.tipo(), contexto.nombreMascota(),
                        contexto.clinica().nombre()))
                .mascotaId(contexto.mascotaId())
                .mascotaNombre(contexto.nombreMascota())
                .referenciaId(referenciaId)
                .fechaCreacion(LocalDateTime.now(relojAplicacion))
                .intentos(intentos)
                .mensajeError(mensajeError)
                .build();
        return guardar(notificacion);
    }

    /** Registra un OMITIDO cuando la mascota desapareció antes del envío. */
    private void registrarSinContexto(TipoNotificacion tipo, Long mascotaId, Long referenciaId) {
        String nombreMascota = "Mascota eliminada";
        guardar(NotificacionEmail.builder()
                .tipo(tipo)
                .estado(EstadoNotificacion.OMITIDO)
                .asunto(plantillaService.asunto(tipo, nombreMascota, "Vetopia"))
                .mascotaId(mascotaId == null ? 0L : mascotaId)
                .mascotaNombre(nombreMascota)
                .referenciaId(referenciaId)
                .fechaCreacion(LocalDateTime.now(relojAplicacion))
                .mensajeError("La mascota ya no existe")
                .build());
    }

    /** Actualiza estado, intentos y error con una transacción corta. */
    private NotificacionEmail guardarEstado(NotificacionEmail notificacion, EstadoNotificacion estado,
            String mensajeError, int intentos) {
        notificacion.setEstado(estado);
        notificacion.setIntentos(intentos);
        notificacion.setMensajeError(recortar(mensajeError));
        return guardar(notificacion);
    }

    /** Consulta el límite de un correo de tratamiento por mascota y día. */
    private boolean yaSeNotificoTratamientoHoy(Long mascotaId) {
        LocalDate hoy = LocalDate.now(relojAplicacion);
        LocalDateTime inicio = hoy.atStartOfDay();
        LocalDateTime fin = hoy.plusDays(1).atStartOfDay().minusNanos(1);
        return notificacionRepository.existsByMascotaIdAndTipoAndEstadoNotInAndFechaCreacionBetween(
                mascotaId, TipoNotificacion.TRATAMIENTO_APLICADO, ESTADOS_NO_DIFICULTAN_REENVIO, inicio, fin);
    }

    /**
     * Guarda cada cambio de estado en su propia transacción. Esto es clave cuando
     * el listener se ejecuta justo después del commit: si se reutilizara la
     * transacción que ya se estaba cerrando, el registro se perdería.
     */
    private NotificacionEmail guardar(NotificacionEmail notificacion) {
        TransactionTemplate transaccion = new TransactionTemplate(transactionManager);
        transaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return transaccion.execute(estado -> notificacionRepository.save(notificacion));
    }

    /** Convierte la entidad a DTO para no exponer JPA en la API. */
    private NotificacionDTO mapear(NotificacionEmail notificacion) {
        return new NotificacionDTO(
                notificacion.getId(),
                notificacion.getTipo(),
                notificacion.getEstado(),
                notificacion.getDestinatario(),
                notificacion.getAsunto(),
                notificacion.getMascotaId(),
                notificacion.getMascotaNombre(),
                notificacion.getReferenciaId(),
                notificacion.getFechaCreacion(),
                notificacion.getFechaEnvio(),
                notificacion.getIntentos(),
                notificacion.getMensajeError());
    }

    /** Recorta mensajes largos para que quepan en la columna de auditoría. */
    private String recortar(String mensaje) {
        if (mensaje == null) {
            return null;
        }
        String limpio = mensaje.replaceAll("[\\r\\n]+", " ").trim();
        return limpio.length() <= 500 ? limpio : limpio.substring(0, 500);
    }
}
