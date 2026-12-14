package com.tienda.invoices;

import com.tienda.customers.Address;
import com.tienda.orders.Order;
import com.tienda.orders.OrderItem;
import com.tienda.products.Product;
import com.tienda.products.variant.ProductVariant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** El comprobante por correo: detalle, total, enlace al pedido y nada de HTML sin escapar. No necesita base de datos. */
class InvoiceEmailHtmlTest {

    @Test
    @DisplayName("El correo trae productos, total, dirección y el botón al pedido")
    void comprobante() throws IOException {
        ProductVariant variant = mock(ProductVariant.class, RETURNS_DEEP_STUBS);
        Product product = variant.getProduct();
        when(product.getName()).thenReturn("Blusa <Seda> H&O");
        when(variant.getSize().getLabel()).thenReturn("M");
        when(variant.getColor().getName()).thenReturn("Único");

        Order order = Order.builder()
                .id(UUID.fromString("00000000-0000-0000-0000-000000000001"))
                .orderNumber(1002L)
                .subtotal(new BigDecimal("50.00"))
                .discount(new BigDecimal("4.00"))
                .total(new BigDecimal("46.00"))
                .paidAt(Instant.parse("2026-12-14T20:40:00Z"))
                .address(Address.builder().line1("Av. 25 de Junio 123").city("Machala").province("El Oro").build())
                .items(List.of(OrderItem.builder().variant(variant).quantity(2)
                        .unitPrice(new BigDecimal("25.00")).subtotal(new BigDecimal("50.00")).build()))
                .build();
        Invoice invoice = Invoice.builder().invoiceNumber("001-001-000000001").total(new BigDecimal("46.00")).build();

        String html = InvoiceEmailService.html("Daniel", order, invoice,
                "https://tienda.test/pedido/" + order.getId(), "+593 99 999 9999");

        assertThat(html)
                .contains("¡Gracias por tu compra, Daniel!", "001-001-000000001", "14/12/2026 15:40")
                .contains("Blusa &lt;Seda&gt; H&amp;O", "Talla M", "$50.00", "-$4.00", "$46.00")
                .contains("Av. 25 de Junio 123, Machala, El Oro", "Ver mi pedido")
                .contains("href=\"https://tienda.test/pedido/00000000-0000-0000-0000-000000000001\"")
                .contains("https://wa.me/593999999999")
                .doesNotContain("<Seda>", "· Único");

        // Copia para revisar el diseño a ojo
        Files.writeString(Path.of("target", "correo-comprobante.html"),
                "<meta charset=\"utf-8\">" + html, StandardCharsets.UTF_8);
    }
}
