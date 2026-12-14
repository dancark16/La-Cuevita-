package com.tienda.receipts;

import com.tienda.receipts.ReceiptReport.Status;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Los textos imitan lo que lee Tesseract de comprobantes de bancos; los datos son inventados. */
class ReceiptVerifierTest {

    private static final String PICHINCHA = """
            BANCO PICHINCHA
            ¡Transferencia exitosa!
            $ 23,00
            A Perez Lopez Maria Fern...
            El 14 denoviembre de 2026
            De Torres Vera Juan
            Cuenta destino *** *** 1100
            Banco destino Banco Pichincha
            Cuenta origen 220 100 0098
            N. de comprobante 154163288
            """;

    private static final String GUAYAQUIL = """
            Banco Guayaquil No.0000860312
            $80.00
            TRANSFERENCIA A OTRAS INSTITUCIONES FINANCIERAS
            29/11/2026 13:08:29
            Torres Vera Juan
            Ahorros - 0O4XXX2960
            Maria Perez
            Banco Pichincha Ahorros - 220XXX5261
            Comisión $0.41
            Valor debitado $80.41
            """;

    private static final String DEPOSIT = """
            COOPERATIVA DE AHORRO Y CREDITO
            COMPROBANTE DE DEPOSITO
            FECHA: 2026-11-15
            CUENTA: 2200001100
            VALOR: 23.00
            DOCUMENTO: 55667788
            """;

    private static ReceiptReport verify(String text, String total, String account) {
        return ReceiptVerifier.verify(text, new ReceiptVerifier.Expected(new BigDecimal(total),
                LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 14),
                List.of(new ReceiptVerifier.Account(account, "Maria Fernanda Perez Lopez"))));
    }

    private static Status statusOf(ReceiptReport report, String code) {
        return report.checks().stream().filter(c -> c.code().equals(code)).findFirst().orElseThrow().status();
    }

    @Test
    @DisplayName("Una transferencia correcta pasa todas las comprobaciones")
    void acceptsGoodTransfer() {
        ReceiptReport report = verify(PICHINCHA, "23.00", "2200001100");

        assertThat(report.rejected()).isFalse();
        assertThat(report.number()).isEqualTo("154163288");
        assertThat(report.checks()).extracting(ReceiptReport.Check::status).containsOnly(Status.OK);
    }

    @Test
    @DisplayName("Cuenta oculta con principio y final, comisión aparte y número pegado a \"No.\"")
    void acceptsMaskedAccountWithPrefix() {
        ReceiptReport report = verify(GUAYAQUIL, "80.00", "2201235261");

        assertThat(report.rejected()).isFalse();
        assertThat(report.number()).isEqualTo("0000860312");
        assertThat(report.checks()).extracting(ReceiptReport.Check::status).containsOnly(Status.OK);
    }

    @Test
    @DisplayName("Un depósito en ventanilla con la cuenta completa")
    void acceptsDepositSlip() {
        ReceiptReport report = verify(DEPOSIT, "23.00", "2200001100");

        assertThat(report.rejected()).isFalse();
        assertThat(statusOf(report, "CUENTA")).isEqualTo(Status.OK);
        assertThat(statusOf(report, "FECHA")).isEqualTo(Status.OK);
    }

    @Test
    @DisplayName("Rechaza un pago a otra cuenta")
    void rejectsOtherAccount() {
        ReceiptReport report = ReceiptVerifier.verify(PICHINCHA, new ReceiptVerifier.Expected(new BigDecimal("23.00"),
                LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 14),
                List.of(new ReceiptVerifier.Account("9998887776", "Otra Persona Distinta"))));

        assertThat(report.rejectedBy()).isEqualTo("CUENTA");
    }

    @Test
    @DisplayName("Si la cuenta no coincide pero sale el nombre del titular, pasa a revisión")
    void reviewsWhenHolderMatches() {
        ReceiptReport report = verify(PICHINCHA, "23.00", "9998887776");

        assertThat(report.rejected()).isFalse();
        assertThat(statusOf(report, "CUENTA")).isEqualTo(Status.REVIEW);
    }

    @Test
    @DisplayName("Sin cuentas cargadas no rechaza por la cuenta: la marca para revisar")
    void reviewsWithoutStoreAccounts() {
        ReceiptReport report = ReceiptVerifier.verify(PICHINCHA, new ReceiptVerifier.Expected(new BigDecimal("23.00"),
                LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 14), List.of()));

        assertThat(report.rejected()).isFalse();
        assertThat(statusOf(report, "CUENTA")).isEqualTo(Status.REVIEW);
    }

    @Test
    @DisplayName("Rechaza un valor menor y marca para revisar uno mayor (puede incluir el envío)")
    void checksAmount() {
        assertThat(verify(PICHINCHA, "30.00", "2200001100").rejectedBy()).isEqualTo("VALOR");

        ReceiptReport more = verify(PICHINCHA, "20.00", "2200001100");
        assertThat(more.rejected()).isFalse();
        assertThat(statusOf(more, "VALOR")).isEqualTo(Status.REVIEW);
    }

    @Test
    @DisplayName("Rechaza un comprobante anterior al pedido")
    void rejectsOldReceipt() {
        String old = PICHINCHA.replace("noviembre", "septiembre");

        assertThat(verify(old, "23.00", "2200001100").rejectedBy()).isEqualTo("FECHA");
    }

    @Test
    @DisplayName("Rechaza una imagen que no es un comprobante")
    void rejectsRandomImage() {
        assertThat(verify("Nueva colección\nBlusa talla M\n", "23.00", "2200001100").rejectedBy())
                .isEqualTo("LECTURA");
        assertThat(verify("", "23.00", "2200001100").rejectedBy()).isEqualTo("LECTURA");
    }
}
