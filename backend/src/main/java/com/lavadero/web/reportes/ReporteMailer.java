package com.lavadero.web.reportes;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Manda un reporte en PDF al mail del dueño de un lavadero. El SMTP es uno solo para toda la
 * plataforma ({@code spring.mail.*}); el destinatario sale de la config de cada lavadero.
 */
@Component
public class ReporteMailer {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String remitente;

    public ReporteMailer(ObjectProvider<JavaMailSender> mailSender,
                         @Value("${spring.mail.username:}") String remitente) {
        this.mailSender = mailSender;
        this.remitente = remitente;
    }

    /** Hay SMTP configurado a nivel plataforma. */
    public boolean estaConfigurado() {
        return mailSender.getIfAvailable() != null && remitente != null && !remitente.isBlank();
    }

    public void enviar(String destinatario, String asunto, String cuerpo, byte[] pdf, String nombreArchivo)
            throws MessagingException {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || remitente == null || remitente.isBlank()) {
            throw new MessagingException("Falta configurar el servidor de mail de la plataforma (spring.mail.*)");
        }
        if (destinatario == null || destinatario.isBlank()) {
            throw new MessagingException("El lavadero no tiene un mail de destino configurado");
        }
        MimeMessage mensaje = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
        helper.setFrom(remitente);
        helper.setTo(destinatario.split("\\s*[,;]\\s*"));
        helper.setSubject(asunto);
        helper.setText(cuerpo);
        helper.addAttachment(nombreArchivo, new ByteArrayResource(pdf), "application/pdf");
        sender.send(mensaje);
    }
}
