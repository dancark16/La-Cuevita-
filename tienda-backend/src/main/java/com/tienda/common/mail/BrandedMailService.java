package com.tienda.common.mail;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/** Envía correos sencillos con el diseño de La Cuevita: cabecera azul con logo, un mensaje y un botón. */
@Slf4j
@Service
@RequiredArgsConstructor
public class BrandedMailService {

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${app.mail.from:}")
    private String from;

    public boolean isConfigured() {
        return mailHost != null && !mailHost.isBlank() && mailSender.getIfAvailable() != null;
    }

    /** Envía el correo. Lanza IllegalStateException si el correo no está configurado o falla. */
    public void send(String to, String subject, String title, String intro, String buttonLabel, String buttonUrl, String footer) {
        if (!isConfigured()) {
            throw new IllegalStateException("El correo no está configurado en el servidor");
        }
        try {
            MimeMessage message = mailSender.getObject().createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (from != null && !from.isBlank()) {
                helper.setFrom(from, "La Cuevita");
            }
            helper.setTo(to);
            helper.setSubject(subject);
            // Con versión de texto además del HTML: los filtros de spam desconfían de los correos solo-HTML
            helper.setText(plain(title, intro, buttonUrl, footer), html(title, intro, buttonLabel, buttonUrl, footer));
            helper.addInline("logo", EmailLayout.LOGO, "image/png");
            mailSender.getObject().send(message);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo enviar el correo: " + e.getMessage(), e);
        }
    }

    private static String plain(String title, String intro, String buttonUrl, String footer) {
        StringBuilder text = new StringBuilder(title == null ? "" : title).append("\n\n").append(intro == null ? "" : intro);
        if (buttonUrl != null) {
            text.append("\n\nAbre este enlace:\n").append(buttonUrl);
        }
        return text.append("\n\n").append(footer == null ? "La Cuevita" : footer).append('\n').toString();
    }

    private static String html(String title, String intro, String buttonLabel, String buttonUrl, String footer) {
        String body = EmailLayout.title(title) + EmailLayout.paragraph(EmailLayout.esc(intro));
        if (buttonUrl != null) {
            body += EmailLayout.button(buttonUrl, buttonLabel, "#ff4fa3") + EmailLayout.fallbackLink(buttonUrl);
        }
        return EmailLayout.page(intro, body, EmailLayout.esc(footer == null ? "La Cuevita" : footer));
    }
}
