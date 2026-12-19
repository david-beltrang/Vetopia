package com.vetopia.notificacion;

import java.net.URI;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.vetopia.entities.Factura;
import com.vetopia.event.CuentaCobroEnviadaEvent;
import com.vetopia.event.MascotaDadaDeAltaEvent;
import com.vetopia.event.PagoConfirmadoEvent;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.service.cobro.CobroService;

import jakarta.annotation.PostConstruct;

/**
 * Envía la cuenta de cobro cuando se emite la factura y cuando el personal la
 * reenvía. Un fallo de SMTP nunca debe afectar a la facturación.
 */
@Component
public class CuentaCobroMailListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(CuentaCobroMailListener.class);

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    private CobroService cobroService;

    /** Opcional: sin configuración SMTP la aplicación debe seguir arrancando. */
    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${app.correo.enabled:true}")
    private boolean correoHabilitado;

    @Value("${app.correo.remitente:no-reply@vetopia.com}")
    private String remitente;

    @Value("${app.clinica.nombre:Vetopia}")
    private String nombreClinica;

    @Value("${app.frontend.url:http://localhost:4200}")
    private String urlFrontend;

    /** Avisa si el enlace configurado no es una URL absoluta válida. */
    @PostConstruct
    void validarUrlFrontend() {
        try {
            URI uri = URI.create(urlFrontend == null ? "" : urlFrontend);
            if (!Set.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null) {
                LOGGER.warn("app.frontend.url no es absoluta: '{}'. Los correos pueden quedar con enlaces rotos.",
                        urlFrontend);
            }
        } catch (IllegalArgumentException ex) {
            LOGGER.warn("app.frontend.url no es válida: '{}'.", urlFrontend, ex);
        }
    }

    /** Envío inicial tras dar de alta y emitir la factura. */
    @EventListener
    public void alDarDeAlta(MascotaDadaDeAltaEvent evento) {
        enviar(evento.facturaId());
    }

    /** Reenvío manual solicitado por veterinario o administrador. */
    @EventListener
    public void alReenviar(CuentaCobroEnviadaEvent evento) {
        enviar(evento.facturaId());
    }

    /** Confirmación con la misma referencia del comprobante descargable. */
    @EventListener
    public void alConfirmarPago(PagoConfirmadoEvent evento) {
        if (!correoHabilitado) {
            return;
        }
        if (mailSender == null) {
            LOGGER.warn("No se envió la confirmación de la factura {}: JavaMailSender no está configurado.",
                    evento.facturaId());
            return;
        }
        try {
            Factura factura = facturaRepository.findConDetallePorId(evento.facturaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No se encontró la factura con identificador " + evento.facturaId() + "."));
            String correo = factura.getMascota().getDueno() == null
                    ? null : factura.getMascota().getDueno().getCorreo();
            if (correo == null || correo.isBlank()) {
                LOGGER.warn("No se envió la confirmación de la factura {}: el dueño no tiene correo.",
                        evento.facturaId());
                return;
            }

            String enlace = urlFrontend.replaceAll("/+$", "") + "/cliente/cuentas/" + evento.facturaId();
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(correo);
            mensaje.setSubject(nombreClinica + " - Pago confirmado Nro. " + evento.facturaId());
            mensaje.setText("Hola,\n\n"
                    + "Confirmamos el pago de la factura Nro. " + evento.facturaId()
                    + " por " + factura.getTotal() + " COP.\n"
                    + "Referencia: " + evento.referenciaPago() + "\n\n"
                    + "Puedes descargar el comprobante desde:\n"
                    + enlace + "\n\n"
                    + "Gracias por confiar en " + nombreClinica + ".");
            mailSender.send(mensaje);
            LOGGER.info("Confirmación de pago enviada factura={} referencia={}",
                    evento.facturaId(), evento.referenciaPago());
        } catch (Exception ex) {
            LOGGER.error("No se pudo enviar la confirmación del pago de la factura {}",
                    evento.facturaId(), ex);
        }
    }

    private void enviar(Long facturaId) {
        if (!correoHabilitado) {
            return;
        }
        if (mailSender == null) {
            LOGGER.warn("No se envió la cuenta de la factura {}: JavaMailSender no está configurado.", facturaId);
            return;
        }
        try {
            Factura factura = facturaRepository.findConDetallePorId(facturaId)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No se encontró la factura con identificador " + facturaId + "."));
            String correo = factura.getMascota().getDueno() == null
                    ? null : factura.getMascota().getDueno().getCorreo();
            if (correo == null || correo.isBlank()) {
                LOGGER.warn("No se envió la cuenta de la factura {}: el dueño no tiene correo.", facturaId);
                return;
            }

            String enlace = urlFrontend.replaceAll("/+$", "") + "/cliente/cuentas/" + facturaId;
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(correo);
            mensaje.setSubject(nombreClinica + " - Cuenta de cobro Nro. " + facturaId);
            mensaje.setText("Hola,\n\n"
                    + "Adjuntamos la cuenta de cobro de la factura Nro. " + facturaId
                    + " por un total de " + factura.getTotal() + " COP.\n\n"
                    + "Puedes ver el detalle y realizar el pago en:\n" + enlace + "\n\n"
                    + "Gracias por confiar en " + nombreClinica + ".");
            mailSender.send(mensaje);
            cobroService.registrarEnvio(facturaId);
            LOGGER.info("Cuenta de cobro enviada factura={} correo={}", facturaId, correo);
        } catch (Exception ex) {
            LOGGER.error("No se pudo enviar la cuenta de cobro de la factura {}", facturaId, ex);
        }
    }
}
