package com.tienda.shipping;

import com.tienda.common.mail.EmailLayout;
import com.tienda.orders.Order;
import com.tienda.orders.OrderRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

/** Avisa por correo a la clienta cuando su pedido sale, cambia o se entrega. Sin correo configurado no hace nada. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShippingNotificationService {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final OrderRepository orderRepository;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${app.mail.from:}")
    private String from;

    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    public void notifyShippedAfterCommit(UUID orderId) {
        afterCommit(() -> sendAsync(orderId, null));
    }

    public void notifyUpdateAfterCommit(UUID orderId, String message) {
        afterCommit(() -> sendAsync(orderId, message));
    }

    private void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    @Async
    public void sendAsync(UUID orderId, String update) {
        try {
            send(orderId, update);
        } catch (RuntimeException e) {
            log.warn("No se pudo avisar del envío del pedido {}", orderId, e);
        }
    }

    @Transactional(readOnly = true)
    public void send(UUID orderId, String update) {
        if (mailHost == null || mailHost.isBlank() || mailSender.getIfAvailable() == null) {
            log.info("Correo sin configurar: no se avisó del envío del pedido {}", orderId);
            return;
        }
        Order order = orderRepository.findById(orderId).orElseThrow();
        String to = order.getCustomer().getEmail();
        if (to == null || to.isBlank()) {
            return;
        }
        boolean first = update == null;
        boolean pickup = order.getAddress() == null;
        String subject = first
                ? "Tu pedido #" + order.getOrderNumber() + (pickup ? " está listo para retirar" : " va en camino")
                : "Novedad de tu pedido #" + order.getOrderNumber();
        try {
            MimeMessage message = mailSender.getObject().createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (from != null && !from.isBlank()) {
                helper.setFrom(from, "La Cuevita");
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(plain(order, update), html(order, update));
            helper.addInline("logo", EmailLayout.LOGO, "image/png");
            mailSender.getObject().send(message);
            log.info("Aviso de envío del pedido #{} enviado a {}", order.getOrderNumber(), to);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo enviar el correo: " + e.getMessage(), e);
        }
    }

    private String html(Order order, String update) {
        boolean pickup = order.getAddress() == null;
        String title = update == null ? (pickup ? "¡Tu pedido está listo!" : "¡Tu pedido va en camino!") : "Novedad de tu pedido";
        String intro = update == null
                ? (pickup ? "Tu pedido #" + order.getOrderNumber() + " ya está listo para que lo retires en el local."
                        : "Ya despachamos tu pedido #" + order.getOrderNumber() + ". Aquí tienes los datos para seguirlo.")
                : esc(update);
        StringBuilder rows = new StringBuilder();
        if (order.getCarrierName() != null) {
            rows.append(row("Transportista", esc(order.getCarrierName())));
        }
        if (order.getTrackingNumber() != null) {
            rows.append(row("Número de guía", esc(order.getTrackingNumber())));
        }
        String orderUrl = orderUrl(order);
        StringBuilder body = new StringBuilder(EmailLayout.title(title)).append(EmailLayout.paragraph(intro));
        if (rows.length() > 0) {
            body.append("<table role=\"presentation\" width=\"100%\" style=\"border-collapse:collapse;background:#f5f8ff;border-radius:12px\">")
                    .append(rows).append("</table>");
        }
        if (order.getTrackingUrl() != null) {
            body.append(EmailLayout.button(order.getTrackingUrl(), "Rastrear mi paquete", "#ff4fa3"));
        }
        body.append(EmailLayout.button(orderUrl, "Ver mi pedido", "#1f3a93")).append(EmailLayout.fallbackLink(orderUrl));
        return EmailLayout.page(title + " Pedido #" + order.getOrderNumber(), body.toString(),
                "<b>La Cuevita</b> · Ropa con actitud<br>Recibes este correo porque hiciste un pedido en nuestra tienda.");
    }

    private String orderUrl(Order order) {
        return frontendUrl.replaceAll("/+$", "") + "/pedido/" + order.getId();
    }

    private String plain(Order order, String update) {
        StringBuilder text = new StringBuilder(update == null
                ? (order.getAddress() == null ? "¡Tu pedido #" + order.getOrderNumber() + " está listo para retirar en el local!"
                        : "¡Tu pedido #" + order.getOrderNumber() + " va en camino!")
                : "Novedad de tu pedido #" + order.getOrderNumber() + ": " + update);
        if (order.getCarrierName() != null) {
            text.append("\nTransportista: ").append(order.getCarrierName());
        }
        if (order.getTrackingNumber() != null) {
            text.append("\nNúmero de guía: ").append(order.getTrackingNumber());
        }
        if (order.getTrackingUrl() != null) {
            text.append("\nRastrear: ").append(order.getTrackingUrl());
        }
        return text.append("\n\nVer mi pedido: ").append(orderUrl(order)).append("\n\nLa Cuevita\n").toString();
    }

    private static String row(String label, String value) {
        return "<tr><td style=\"padding:12px 16px;font-size:13px;color:#4a5d78;border-bottom:1px solid #cfe3f2\">" + label
                + "</td><td style=\"padding:12px 16px;font-size:15px;font-weight:bold;text-align:right;border-bottom:1px solid #cfe3f2\">"
                + value + "</td></tr>";
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
