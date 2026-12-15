package com.tienda;

import com.fasterxml.jackson.databind.JsonNode;
import com.tienda.products.variant.ProductVariant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ShippingCostTest extends IntegrationTestBase {

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    private JsonNode quote(String province, String city, int units) throws Exception {
        String response = mvc.perform(get("/api/store/shipping/quote").param("province", province)
                        .param("city", city).param("units", String.valueOf(units)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json(response);
    }

    private JsonNode order(String token, ProductVariant variant, int quantity, String method, Map<String, Object> address) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("customerProfile", Map.of("idType", "CEDULA", "idNumber", String.format("%010d", Math.abs(token.hashCode()) % 1_000_000_000L),
                "firstName", "Ana", "lastName", "Prueba", "phone", "0999999999"));
        body.put("items", List.of(item(variant, quantity)));
        body.put("deliveryMethod", method);
        if (address != null) {
            body.put("address", address);
        }
        String response = mvc.perform(post("/api/orders").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsString(body)))
                .andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString();
        return json(response);
    }

    @Test
    @DisplayName("La cotización toma el precio de la zona de la ciudad y suma kilos adicionales")
    void quoteByZone() throws Exception {
        JsonNode quito = quote("Pichincha", "Quito", 1);
        assertThat(quito.get("cost").decimalValue()).isEqualByComparingTo("6.16");
        assertThat(quito.get("billedKg").asInt()).isEqualTo(2);

        // 6 prendas pesan 2,4 kg: se cobran 3 kg (el segundo kilo adicional de la zona)
        assertThat(quote("Pichincha", "Quito", 6).get("cost").decimalValue()).isEqualByComparingTo("7.11");
        assertThat(quote("Guayas", "Guayaquil", 1).get("cost").decimalValue()).isEqualByComparingTo("5.50");
        assertThat(quote("El Oro", "machala", 1).get("cost").decimalValue()).isEqualByComparingTo("2.67");
        assertThat(quote("Galápagos", "San Cristóbal", 1).get("cost").decimalValue()).isEqualByComparingTo("13.33");
    }

    @Test
    @DisplayName("Una localidad que no está en la lista paga la zona más cara de su provincia")
    void unknownCity() throws Exception {
        assertThat(quote("Pichincha", "Un caserío", 1).get("cost").decimalValue()).isEqualByComparingTo("7.29");
        mvc.perform(get("/api/store/shipping/quote").param("province", "Atlantida"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Con envío, el total del pedido incluye el costo calculado por el servidor")
    void shippingAddsToTotal() throws Exception {
        ProductVariant variant = newVariant(5, "20.00");
        String token = newCustomerToken();
        JsonNode created = order(token, variant, 2, "SHIPPING",
                Map.of("line1", "Av. Siempre Viva 123", "city", "Quito", "province", "Pichincha"));

        assertThat(created.get("deliveryMethod").asText()).isEqualTo("SHIPPING");
        assertThat(created.get("shippingCost").decimalValue()).isEqualByComparingTo("6.16");
        assertThat(created.get("subtotal").decimalValue()).isEqualByComparingTo("40.00");
        assertThat(created.get("total").decimalValue()).isEqualByComparingTo("46.16");
    }

    @Test
    @DisplayName("Retirando en el local no se pide dirección ni se cobra envío")
    void pickupIsFree() throws Exception {
        ProductVariant variant = newVariant(5, "20.00");
        JsonNode created = order(newCustomerToken(), variant, 1, "PICKUP", null);

        assertThat(created.get("deliveryMethod").asText()).isEqualTo("PICKUP");
        assertThat(created.get("shippingCost").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(created.get("total").decimalValue()).isEqualByComparingTo("20.00");
        assertThat(created.get("address").isNull()).isTrue();
    }

    @Test
    @DisplayName("Un envío sin dirección se rechaza")
    void shippingNeedsAddress() throws Exception {
        ProductVariant variant = newVariant(5, "20.00");
        Map<String, Object> body = new HashMap<>();
        body.put("customerProfile", Map.of("idType", "CEDULA", "idNumber", "0912345679",
                "firstName", "Ana", "lastName", "Prueba", "phone", "0999999999"));
        body.put("items", List.of(item(variant, 1)));
        body.put("deliveryMethod", "SHIPPING");
        mvc.perform(post("/api/orders").header("Authorization", "Bearer " + newCustomerToken())
                        .contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("La factura de un envío lleva una línea de envío y suma el total del pedido")
    void invoiceHasShippingLine() throws Exception {
        ProductVariant variant = newVariant(5, "20.00");
        String token = newCustomerToken();
        UUID id = UUID.fromString(order(token, variant, 1, "SHIPPING",
                Map.of("line1", "Calle 1", "city", "Machala", "province", "El Oro")).get("id").asText());
        uploadReceipt(token, id).andExpect(status().is2xxSuccessful());
        adminPost("/api/admin/orders/" + id + "/confirm-payment").andExpect(status().is2xxSuccessful());

        JsonNode invoice = json(asAdmin(get("/api/orders/" + id + "/invoice")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(invoice.get("total").decimalValue()).isEqualByComparingTo("22.67");
        Integer lines = jdbc.queryForObject("SELECT count(*) FROM invoice_items WHERE invoice_id = ?::uuid AND description = 'Envío' AND subtotal = 2.67",
                Integer.class, invoice.get("id").asText());
        assertThat(lines).isEqualTo(1);
    }

    @Test
    @DisplayName("El administrador cambia el precio de una zona y la cotización lo usa")
    void adminEditsZone() throws Exception {
        asAdmin(put("/api/admin/shipping/zones/NACIONAL").contentType(MediaType.APPLICATION_JSON)
                .content("{\"basePrice\":8.00,\"extraKgPrice\":1.50}")).andExpect(status().isOk());
        try {
            assertThat(quote("Loja", "Catamayo", 1).get("cost").decimalValue()).isEqualByComparingTo("8.00");
        } finally {
            asAdmin(put("/api/admin/shipping/zones/NACIONAL").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"basePrice\":7.29,\"extraKgPrice\":1.18}")).andExpect(status().isOk());
        }
        // Una clienta no puede cambiar precios
        mvc.perform(put("/api/admin/shipping/zones/NACIONAL").header("Authorization", "Bearer " + newCustomerToken())
                .contentType(MediaType.APPLICATION_JSON).content("{\"basePrice\":0,\"extraKgPrice\":0}"))
                .andExpect(status().isForbidden());
    }
}
