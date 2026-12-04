package com.tienda;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Datos de facturación (salen en la factura) y transportistas (salen al enviar un pedido). */
class BillingAndCarriersTest extends IntegrationTestBase {

    private void saveBilling(String businessName, String ruc) throws Exception {
        asAdmin(put("/api/admin/settings/billing").contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(Map.of(
                        "businessName", businessName,
                        "tradeName", "La Cuevita Prueba",
                        "ruc", ruc,
                        "headOfficeAddress", "Av. de Prueba 123 y Calle Falsa, Quito",
                        "accountingRequired", false))))
                .andExpect(status().isOk());
    }

    private String createCarrier(String name, String trackingUrl) throws Exception {
        String body = adminPost("/api/admin/carriers", Map.of("name", name, "trackingUrl", trackingUrl, "active", true))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        return json(body).get("id").asText();
    }

    // ------------------------------------------------------------ datos de facturación

    @Test
    @DisplayName("Los datos de facturación se guardan y se leen igual")
    void billingProfileIsSavedAndRead() throws Exception {
        saveBilling("Empresa de Prueba S.A.", "1790012345001");

        asAdmin(get("/api/admin/settings/billing")).andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("Empresa de Prueba S.A."))
                .andExpect(jsonPath("$.ruc").value("1790012345001"))
                .andExpect(jsonPath("$.headOfficeAddress").value("Av. de Prueba 123 y Calle Falsa, Quito"))
                .andExpect(jsonPath("$.accountingRequired").value(false));
    }

    @Test
    @DisplayName("Los datos de facturación salen escritos en la factura PDF del pedido")
    void billingProfileAppearsOnInvoicePdf() throws Exception {
        String ruc = "1790099999001";
        saveBilling("Razon Social Unica Prueba", ruc);
        String token = newCustomerToken();
        UUID orderId = placeOrder(token, newVariant(5, "20.00"), 1);
        adminPost("/api/admin/orders/" + orderId + "/confirm-payment").andExpect(status().isOk());

        byte[] pdf = asAdmin(get("/api/orders/" + orderId + "/invoice/pdf")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        try (PDDocument document = PDDocument.load(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Razon Social Unica Prueba").contains(ruc).contains("Av. de Prueba 123");
        }
    }

    @Test
    @DisplayName("Un administrador normal también puede guardar los datos de facturación, la clienta no")
    void onlyPanelAccountsCanChangeBilling() throws Exception {
        mvc.perform(put("/api/admin/settings/billing").header("Authorization", "Bearer " + newCustomerToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"businessName\":\"X\",\"accountingRequired\":false}"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ transportistas

    @Test
    @DisplayName("Se crea un transportista, aparece en la lista, se edita y se elimina")
    void carrierCrud() throws Exception {
        String name = "Transportista " + UUID.randomUUID().toString().substring(0, 6);
        String id = createCarrier(name, "https://rastreo.test/{guia}");

        String list = asAdmin(get("/api/admin/carriers")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(list).contains(name);

        asAdmin(put("/api/admin/carriers/" + id).contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(Map.of("name", name + " editado", "trackingUrl", "https://rastreo.test/{guia}", "active", true))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value(name + " editado"));

        asAdmin(delete("/api/admin/carriers/" + id)).andExpect(status().is2xxSuccessful());
        assertThat(asAdmin(get("/api/admin/carriers")).andReturn().getResponse().getContentAsString()).doesNotContain(name);
    }

    @Test
    @DisplayName("Al enviar con un transportista, el pedido guarda su nombre y el enlace de rastreo con la guía puesta")
    void shippingWithCarrierBuildsTrackingLink() throws Exception {
        String name = "Courier " + UUID.randomUUID().toString().substring(0, 6);
        String carrierId = createCarrier(name, "https://rastreo.test/buscar?guia={guia}");
        String token = newCustomerToken();
        UUID orderId = placeOrder(token, newVariant(5, "20.00"), 1);
        adminPost("/api/admin/orders/" + orderId + "/confirm-payment").andExpect(status().isOk());

        adminPost("/api/admin/orders/" + orderId + "/ship", Map.of("carrierId", carrierId, "trackingNumber", "GU-777 A"))
                .andExpect(status().isOk());

        JsonNode tracking = orderAsAdmin(orderId).get("tracking");
        assertThat(tracking.get("carrierName").asText()).isEqualTo(name);
        assertThat(tracking.get("trackingNumber").asText()).isEqualTo("GU-777 A");
        // la guía va dentro del enlace, con los espacios convertidos para que el enlace funcione
        assertThat(tracking.get("trackingUrl").asText()).isEqualTo("https://rastreo.test/buscar?guia=GU-777+A");

        // la clienta ve lo mismo en su pedido
        JsonNode mine = json(mvc.perform(get("/api/orders/" + orderId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(mine.get("tracking").get("trackingUrl").asText()).isEqualTo("https://rastreo.test/buscar?guia=GU-777+A");
    }

    @Test
    @DisplayName("Un enlace escrito en el propio pedido manda sobre el enlace general del transportista")
    void ownLinkOnOrderOverridesCarrierLink() throws Exception {
        String carrierId = createCarrier("Courier " + UUID.randomUUID().toString().substring(0, 6), "https://general.test/{guia}");
        UUID orderId = placeOrder(newCustomerToken(), newVariant(5, "20.00"), 1);
        adminPost("/api/admin/orders/" + orderId + "/confirm-payment").andExpect(status().isOk());

        adminPost("/api/admin/orders/" + orderId + "/ship",
                Map.of("carrierId", carrierId, "trackingNumber", "X-1", "trackingUrl", "https://propio.test/pedido/abc"))
                .andExpect(status().isOk());

        JsonNode tracking = orderAsAdmin(orderId).get("tracking");
        assertThat(tracking.get("trackingNumber").asText()).isEqualTo("X-1");
        assertThat(tracking.get("trackingUrl").asText()).isEqualTo("https://propio.test/pedido/abc");
    }

    @Test
    @DisplayName("El enlace propio del pedido sirve aunque el transportista no tenga enlace general")
    void ownLinkWorksWithCarrierThatHasNoLink() throws Exception {
        String carrierId = createCarrier("Moto " + UUID.randomUUID().toString().substring(0, 6), "");
        UUID orderId = placeOrder(newCustomerToken(), newVariant(5, "20.00"), 1);
        adminPost("/api/admin/orders/" + orderId + "/confirm-payment").andExpect(status().isOk());

        adminPost("/api/admin/orders/" + orderId + "/ship",
                Map.of("carrierId", carrierId, "trackingUrl", "https://maps.test/ubicacion/123"))
                .andExpect(status().isOk());

        assertThat(orderAsAdmin(orderId).get("tracking").get("trackingUrl").asText()).isEqualTo("https://maps.test/ubicacion/123");
    }

    @Test
    @DisplayName("Un enlace de rastreo que no empieza con http(s) se rechaza (nada de javascript:)")
    void unsafeTrackingLinkIsRejected() throws Exception {
        String carrierId = createCarrier("Courier " + UUID.randomUUID().toString().substring(0, 6), "");
        UUID orderId = placeOrder(newCustomerToken(), newVariant(5, "20.00"), 1);
        adminPost("/api/admin/orders/" + orderId + "/confirm-payment").andExpect(status().isOk());

        for (String bad : new String[]{"javascript:alert(1)", "ftp://x.test/a", "no es un enlace"}) {
            adminPost("/api/admin/orders/" + orderId + "/ship", Map.of("carrierId", carrierId, "trackingUrl", bad))
                    .andExpect(status().isBadRequest());
        }
        assertThat(orderAsAdmin(orderId).get("status").asText()).isEqualTo("PAID");
    }

    @Test
    @DisplayName("Un transportista sin enlace de rastreo muestra solo la guía")
    void carrierWithoutTrackingLinkShowsOnlyGuide() throws Exception {
        String carrierId = createCarrier("Entrega sin enlace " + UUID.randomUUID().toString().substring(0, 6), "");
        UUID orderId = placeOrder(newCustomerToken(), newVariant(5, "20.00"), 1);
        adminPost("/api/admin/orders/" + orderId + "/confirm-payment").andExpect(status().isOk());

        adminPost("/api/admin/orders/" + orderId + "/ship", Map.of("carrierId", carrierId, "trackingNumber", "ABC-1"))
                .andExpect(status().isOk());

        JsonNode tracking = orderAsAdmin(orderId).get("tracking");
        assertThat(tracking.get("trackingNumber").asText()).isEqualTo("ABC-1");
        assertThat(tracking.get("trackingUrl").isNull()).isTrue();
    }
}
