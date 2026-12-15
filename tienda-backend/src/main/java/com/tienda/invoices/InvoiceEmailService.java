package com.tienda.invoices;

import com.tienda.common.mail.EmailLayout;
import com.tienda.orders.Order;
import com.tienda.orders.OrderItem;
import com.tienda.orders.OrderRepository;
import com.tienda.settings.StoreSettings;
import com.tienda.settings.StoreSettingsRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Locale;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Envía la factura por correo a la clienta: un mensaje con el diseño de La Cuevita y el PDF adjunto.
 * Si el correo no está configurado (MAIL_HOST vacío) no hace nada y lo deja en el log.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceEmailService {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.of("America/Guayaquil"));

    private final ObjectProvider<JavaMailSender> mailSender;
    private final OrderRepository orderRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoicePdfService pdfService;
    private final StoreSettingsRepository settingsRepository;
    private final PlatformTransactionManager transactionManager;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${app.mail.from:}")
    private String from;

    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    public boolean isConfigured() {
        return mailHost != null && !mailHost.isBlank() && mailSender.getIfAvailable() != null;
    }

    /** Programa el envío para cuando termine la transacción actual (así el pedido ya está guardado). */
    public void sendAfterCommit(UUID orderId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendAsync(orderId);
                }
            });
        } else {
            sendAsync(orderId);
        }
    }

    @Async
    public void sendAsync(UUID orderId) {
        try {
            // Transacción propia: el correo lee el pedido con sus productos, y esta llamada no pasa por @Transactional
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            tx.setReadOnly(true);
            tx.executeWithoutResult(status -> send(orderId));
        } catch (RuntimeException e) {
            log.warn("No se pudo enviar la factura del pedido {} por correo", orderId, e);
        }
    }

    /** Envía (o reenvía) la factura. Lanza excepción si el correo no está configurado o falla. */
    @Transactional(readOnly = true)
    public void send(UUID orderId) {
        if (!isConfigured()) {
            log.info("Correo sin configurar (MAIL_HOST): la factura del pedido {} no se envió", orderId);
            throw new IllegalStateException("El correo no está configurado en el servidor (MAIL_HOST, MAIL_USERNAME, MAIL_PASSWORD)");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        Invoice invoice = invoiceRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalStateException("El pedido aún no tiene factura"));
        String to = order.getCustomer().getEmail();
        if (to == null || to.isBlank()) {
            throw new IllegalStateException("La clienta no tiene correo");
        }

        byte[] pdf = pdfService.render(invoice);
        String name = order.getCustomer().getFirstName() != null ? order.getCustomer().getFirstName().trim() : "";
        String orderUrl = frontendUrl.replaceAll("/+$", "") + "/pedido/" + order.getId();
        String whatsapp = settingsRepository.findById((short) 1).map(StoreSettings::getWhatsappNumber).orElse(null);

        try {
            MimeMessage message = mailSender.getObject().createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (from != null && !from.isBlank()) {
                helper.setFrom(from, "La Cuevita");
            }
            helper.setTo(to);
            helper.setSubject("Tu comprobante de compra · Pedido #" + order.getOrderNumber() + " · La Cuevita");
            helper.setText(plain(name, order, invoice, orderUrl), html(name, order, invoice, orderUrl, whatsapp));
            helper.addInline("logo", EmailLayout.LOGO, "image/png");
            helper.addAttachment("Comprobante-" + invoice.getInvoiceNumber() + ".pdf", new ByteArrayResource(pdf), "application/pdf");
            mailSender.getObject().send(message);
            log.info("Factura del pedido #{} enviada a {}", order.getOrderNumber(), to);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo enviar el correo: " + e.getMessage(), e);
        }
    }

    static String html(String name, Order order, Invoice invoice, String orderUrl, String whatsapp) {
        String hello = name.isBlank() ? "¡Gracias por tu compra!" : "¡Gracias por tu compra, " + name + "!";
        StringBuilder body = new StringBuilder()
                .append("<div style=\"display:inline-block;margin:0 0 14px;padding:6px 14px;border-radius:999px;background:#e3f6ea;color:#137a43;font-size:13px;font-weight:bold\">&#10003; Pago confirmado</div>")
                .append(EmailLayout.title(hello))
                .append(EmailLayout.paragraph("Recibimos tu pago. Este es el resumen de tu pedido y en el archivo adjunto va tu comprobante en PDF."));

        body.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"border-collapse:collapse;background:#f5f8ff;border-radius:12px\">")
                .append(detail("Pedido", "#" + order.getOrderNumber()))
                .append(detail("Comprobante N.º", String.valueOf(invoice.getInvoiceNumber())))
                .append(detail("Fecha", date(order)))
                .append(detail("Forma de pago", "Transferencia bancaria"))
                .append("</table>");

        body.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"border-collapse:collapse;margin-top:22px\">")
                .append("<tr><td style=\"padding:0 0 8px;font-size:11px;font-weight:bold;letter-spacing:1px;color:#1f3a93;border-bottom:2px solid #1f3a93\">PRODUCTO</td>")
                .append("<td align=\"center\" style=\"padding:0 8px 8px;font-size:11px;font-weight:bold;letter-spacing:1px;color:#1f3a93;border-bottom:2px solid #1f3a93\">CANT.</td>")
                .append("<td align=\"right\" style=\"padding:0 0 8px;font-size:11px;font-weight:bold;letter-spacing:1px;color:#1f3a93;border-bottom:2px solid #1f3a93\">IMPORTE</td></tr>");
        for (OrderItem item : order.getItems()) {
            body.append("<tr><td style=\"padding:12px 0;border-bottom:1px solid #e3e9f6;font-size:14px;font-weight:bold\">")
                    .append(EmailLayout.esc(item.getVariant().getProduct().getName()))
                    .append("<div style=\"font-size:12px;font-weight:normal;color:#7a8ba3\">")
                    .append(EmailLayout.esc(options(item))).append(" &middot; ").append(money(item.getUnitPrice())).append(" c/u</div></td>")
                    .append("<td align=\"center\" style=\"padding:12px 8px;border-bottom:1px solid #e3e9f6;font-size:14px\">").append(item.getQuantity()).append("</td>")
                    .append("<td align=\"right\" style=\"padding:12px 0;border-bottom:1px solid #e3e9f6;font-size:14px;font-weight:bold;white-space:nowrap\">")
                    .append(money(item.getSubtotal())).append("</td></tr>");
        }
        body.append(total("Subtotal", money(order.getSubtotal()), false));
        if (order.getDiscount() != null && order.getDiscount().signum() > 0) {
            body.append(total("Descuento", "-" + money(order.getDiscount()), false));
        }
        if (order.getShippingCost() != null && order.getShippingCost().signum() > 0) {
            body.append(total("Envío", money(order.getShippingCost()), false));
        }
        body.append(total("Total pagado", money(invoice.getTotal()), true)).append("</table>");

        String address = address(order);
        boolean pickup = order.getAddress() == null;
        if (pickup) {
            body.append("<div style=\"margin-top:22px;padding:14px 16px;border-left:4px solid #ff4fa3;background:#fff5fa;border-radius:0 10px 10px 0\">")
                    .append("<div style=\"font-size:11px;font-weight:bold;letter-spacing:1px;color:#b3256d\">ENTREGA</div>")
                    .append("<div style=\"margin-top:4px;font-size:14px;line-height:1.5\">Retiras tu pedido en el local. Te avisamos cuando est&eacute; listo.</div></div>");
        } else if (!address.isBlank()) {
            body.append("<div style=\"margin-top:22px;padding:14px 16px;border-left:4px solid #ff4fa3;background:#fff5fa;border-radius:0 10px 10px 0\">")
                    .append("<div style=\"font-size:11px;font-weight:bold;letter-spacing:1px;color:#b3256d\">DIRECCIÓN DE ENTREGA</div>")
                    .append("<div style=\"margin-top:4px;font-size:14px;line-height:1.5\">").append(EmailLayout.esc(address)).append("</div></div>");
        }

        body.append("<div style=\"margin-top:22px;font-size:14px;line-height:1.9;color:#4a5d78\"><b style=\"color:#14284b\">¿Qué sigue?</b><br>")
                .append(pickup ? "1. Preparamos tu pedido.<br>2. Te avisamos por correo cuando est&eacute; listo para retirar.<br>"
                        : "1. Preparamos tu pedido.<br>2. Te avisamos por correo cuando salga, con los datos para seguirlo.<br>")
                .append("3. Puedes revisar su estado cuando quieras con el botón de abajo.</div>")
                .append(EmailLayout.button(orderUrl, "Ver mi pedido", "#ff4fa3"))
                .append(EmailLayout.fallbackLink(orderUrl));

        String digits = whatsapp == null ? "" : whatsapp.replaceAll("\\D", "");
        String help = digits.isEmpty()
                ? "¿Tienes alguna duda? Responde este correo."
                : "¿Tienes alguna duda? <a href=\"https://wa.me/" + digits + "\" style=\"color:#1f3a93;font-weight:bold\">Escríbenos por WhatsApp</a>.";
        String footer = help + "<br><b>La Cuevita</b> · Ropa con actitud"
                + "<br>Este comprobante no reemplaza la factura electrónica autorizada por el SRI.";
        return EmailLayout.page("Pago confirmado: pedido #" + order.getOrderNumber() + " por " + money(invoice.getTotal()), body.toString(), footer);
    }

    private static String plain(String name, Order order, Invoice invoice, String orderUrl) {
        StringBuilder text = new StringBuilder(name.isBlank() ? "¡Gracias por tu compra!" : "¡Gracias por tu compra, " + name + "!")
                .append("\n\nRecibimos tu pago.\nPedido #").append(order.getOrderNumber())
                .append("\nComprobante N.º ").append(invoice.getInvoiceNumber()).append('\n');
        for (OrderItem item : order.getItems()) {
            text.append("\n- ").append(item.getQuantity()).append(" x ").append(item.getVariant().getProduct().getName())
                    .append(" (").append(options(item)).append("): ").append(money(item.getSubtotal()));
        }
        if (order.getShippingCost() != null && order.getShippingCost().signum() > 0) {
            text.append("\nEnvío: ").append(money(order.getShippingCost()));
        }
        return text.append("\n\nTotal pagado: ").append(money(invoice.getTotal()))
                .append("\n\nVer mi pedido: ").append(orderUrl)
                .append("\n\nEste comprobante no reemplaza la factura electrónica autorizada por el SRI.\nLa Cuevita\n").toString();
    }

    private static String detail(String label, String value) {
        return "<tr><td style=\"padding:9px 16px;font-size:13px;color:#4a5d78\">" + label
                + "</td><td align=\"right\" style=\"padding:9px 16px;font-size:14px;font-weight:bold\">" + EmailLayout.esc(value) + "</td></tr>";
    }

    private static String total(String label, String value, boolean main) {
        String size = main ? "20px;font-weight:bold;color:#e6338a" : "14px;color:#4a5d78";
        return "<tr><td colspan=\"2\" align=\"right\" style=\"padding:" + (main ? "12px" : "8px") + " 8px 0;font-size:" + size + "\">" + label
                + "</td><td align=\"right\" style=\"padding:" + (main ? "12px" : "8px") + " 0 0;font-size:" + size + ";white-space:nowrap\">" + value + "</td></tr>";
    }

    /** «Talla M · Rojo». El color «Único» es el que pone el importador cuando no hay color: no se muestra. */
    private static String options(OrderItem item) {
        String size = "Talla " + item.getVariant().getSize().getLabel();
        String color = item.getVariant().getColor().getName();
        return color == null || color.equalsIgnoreCase("Único") ? size : size + " · " + color;
    }

    private static String address(Order order) {
        var a = order.getAddress();
        if (a == null) {
            return "";
        }
        return Stream.of(a.getLine1(), a.getLine2(), a.getCity(), a.getProvince())
                .filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining(", "));
    }

    private static String date(Order order) {
        Instant when = order.getPaidAt() != null ? order.getPaidAt() : order.getCreatedAt();
        return when == null ? "" : DATE.format(when);
    }

    private static String money(BigDecimal value) {
        return "$" + String.format(Locale.US, "%.2f", value == null ? 0.0 : value.doubleValue());
    }
}
