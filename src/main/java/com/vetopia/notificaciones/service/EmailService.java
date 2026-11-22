package com.vetopia.notificaciones.service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.vetopia.exception.ParametroInvalidoException;
import com.vetopia.notificaciones.config.MailProperties;
import com.vetopia.notificaciones.dto.AdjuntoCorreo;
import com.vetopia.notificaciones.dto.MensajeCorreo;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/** Envío de bajo nivel: arma el mensaje y delega en el SMTP, sin reglas de negocio. */
@Service
public class EmailService {

    private static final Pattern CORREO_VALIDO =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final String RUTA_LOGO = "email/logo.png";

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private MailProperties propiedades;

    /**
     * Envía un mensaje con texto plano, HTML, logo embebido y adjuntos.
     *
     * @throws MessagingException            si el SMTP falla
     * @throws UnsupportedEncodingException si el nombre del remitente no es válido
     */
    public void enviar(MensajeCorreo mensaje) throws MessagingException, UnsupportedEncodingException {
        validarDestinatario(mensaje.destinatario());
        MimeMessage mime = mailSender.createMimeMessage();
        // MIXED_RELATED permite combinar imagen embebida (cid) y adjuntos.
        MimeMessageHelper helper = new MimeMessageHelper(mime,
                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());
        helper.setFrom(propiedades.remitente(), propiedades.nombreRemitente());
        helper.setTo(mensaje.destinatario());
        helper.setSubject(mensaje.asunto());
        helper.setText(mensaje.texto(), mensaje.html());
        helper.addInline("logo", new ClassPathResource(RUTA_LOGO));
        for (AdjuntoCorreo adjunto : mensaje.adjuntos()) {
            helper.addAttachment(adjunto.nombre(),
                    new ByteArrayResource(adjunto.contenido()), adjunto.contentType());
        }
        mailSender.send(mime);
    }

    /** Valida el correo antes de pasarlo a JavaMail para evitar inyección de cabeceras. */
    public boolean esCorreoValido(String correo) {
        return correo != null && !correo.contains("\n") && !correo.contains("\r")
                && CORREO_VALIDO.matcher(correo.trim()).matches();
    }

    /** Rechaza direcciones con saltos de línea o con un formato evidentemente inválido. */
    private void validarDestinatario(String correo) {
        if (!esCorreoValido(correo)) {
            throw new ParametroInvalidoException("El destinatario del correo no es válido.");
        }
    }
}
