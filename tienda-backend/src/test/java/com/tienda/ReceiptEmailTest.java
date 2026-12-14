package com.tienda;

import com.tienda.products.variant.ProductVariant;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;

import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Al confirmar un pago sale el comprobante con el detalle del pedido y el enlace para verlo. No envía nada real. */
@TestPropertySource(properties = {"spring.mail.host=correo.prueba", "app.mail.from=tienda@lacuevita.test",
        "app.frontend-url=https://tienda.test"})
class ReceiptEmailTest extends IntegrationTestBase {

    @MockBean private JavaMailSender mailSender;

    @Test
    @DisplayName("Confirmar el pago envía el comprobante con productos, total y botón al pedido")
    void confirmingPaymentSendsReceipt() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        ProductVariant variant = newVariant(5, "20.00");
        String token = newCustomerToken();
        UUID orderId = placeOrder(token, variant, 2);
        uploadReceipt(token, orderId).andExpect(status().is2xxSuccessful());

        adminPost("/api/admin/orders/" + orderId + "/confirm-payment").andExpect(status().isOk());

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(sent.capture());
        MimeMessage message = sent.getValue();
        message.saveChanges();
        assertThat(message.getSubject()).startsWith("Tu comprobante de compra");
        assertThat(text(message))
                .contains(variant.getProduct().getName(), "$40.00", "Ver mi pedido")
                .contains("https://tienda.test/pedido/" + orderId);
    }

    /** Todo el texto del mensaje (versión simple y HTML), sin los adjuntos. */
    private static String text(Part part) throws Exception {
        if (part.isMimeType("text/*")) {
            return (String) part.getContent();
        }
        StringBuilder all = new StringBuilder();
        if (part.getContent() instanceof Multipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                all.append(text(multipart.getBodyPart(i)));
            }
        }
        return all.toString();
    }
}
