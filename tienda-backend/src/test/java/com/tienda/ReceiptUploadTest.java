package com.tienda;

import com.tienda.products.variant.ProductVariant;
import com.tienda.receipts.ReceiptTextReader;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Subida del comprobante con la revisión automática: se simula solo la lectura de la imagen. */
class ReceiptUploadTest extends IntegrationTestBase {

    @MockitoBean
    private ReceiptTextReader reader;

    private void readerSees(String number) {
        String today = DateTimeFormatter.ofPattern("dd/MM/yyyy")
                .format(LocalDate.now(ZoneId.of("America/Guayaquil")));
        when(reader.read(any())).thenReturn(Optional.of("""
                Transferencia exitosa
                $ 20.00
                %s
                N. de comprobante %s
                """.formatted(today, number)));
    }

    private static String newNumber() {
        return String.valueOf(ThreadLocalRandom.current().nextLong(100_000_000L, 999_999_999L));
    }

    @Test
    @DisplayName("Una imagen que no es comprobante se rechaza y no queda guardada")
    void rejectsNonReceipt() throws Exception {
        ProductVariant variant = newVariant(5, "20.00");
        String token = newCustomerToken();
        UUID orderId = placeOrder(token, variant, 1);
        when(reader.read(any())).thenReturn(Optional.of("una foto cualquiera"));

        uploadReceipt(token, orderId).andExpect(status().isBadRequest());

        asAdmin(get("/api/admin/orders/" + orderId)).andExpect(jsonPath("$.hasReceipt").value(false));
    }

    @Test
    @DisplayName("El mismo comprobante no sirve para dos pedidos")
    void rejectsReusedReceipt() throws Exception {
        ProductVariant variant = newVariant(5, "20.00");
        String token = newCustomerToken();
        UUID first = placeOrder(token, variant, 1);
        UUID second = placeOrder(token, variant, 1);
        readerSees(newNumber());

        uploadReceipt(token, first).andExpect(status().isOk());
        uploadReceipt(token, second).andExpect(status().isBadRequest());
        // volver a subirlo en su propio pedido sí se permite
        uploadReceipt(token, first).andExpect(status().isOk());
    }

    @Test
    @DisplayName("El administrador ve lo que se leyó; la clienta no")
    void onlyAdminSeesTheCheck() throws Exception {
        ProductVariant variant = newVariant(5, "20.00");
        String token = newCustomerToken();
        UUID orderId = placeOrder(token, variant, 1);
        readerSees(newNumber());

        uploadReceipt(token, orderId).andExpect(status().isOk())
                .andExpect(jsonPath("$.receiptCheck").doesNotExist());

        String path = "/api/admin/orders/" + orderId + "/receipt-check";
        asAdmin(get(path)).andExpect(status().isOk())
                .andExpect(jsonPath("$.checks[?(@.code == 'VALOR')].status").value("OK"));
        mvc.perform(get(path).header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
    }
}
