package com.tienda.receipts;

import com.tienda.receipts.ReceiptReport.Check;
import com.tienda.receipts.ReceiptReport.Status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Primer filtro de un comprobante. Solo rechaza lo que claramente está mal; lo que no se puede leer con
 * certeza pasa marcado para revisar. Nunca prueba que el dinero llegó: eso lo confirma el administrador.
 */
public final class ReceiptVerifier {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private ReceiptVerifier() {
    }

    public record Account(String number, String holder) {
    }

    public record Expected(BigDecimal total, LocalDate orderDate, LocalDate today, List<Account> accounts) {
    }

    public static ReceiptReport unreadable() {
        return new ReceiptReport(null,
                List.of(review("LECTURA", "Lectura automática",
                        "No se pudo leer el archivo automáticamente: revísalo a mano.")),
                null, null);
    }

    public static ReceiptReport verify(String text, Expected expected) {
        ReceiptParser.Parsed receipt = ReceiptParser.parse(text);
        if (!receipt.looksLikeReceipt()) {
            return reject("LECTURA", "Eso no parece un comprobante de transferencia o depósito. "
                    + "Sube la captura completa y nítida, donde se vean el valor y la cuenta de destino.");
        }

        List<Check> checks = new ArrayList<>();

        // ---- cuenta de destino
        if (expected.accounts().isEmpty()) {
            checks.add(review("CUENTA", "Cuenta de destino",
                    "La tienda no tiene cuentas bancarias cargadas, así que no se pudo comparar."));
        } else {
            Optional<Account> match = expected.accounts().stream()
                    .filter(a -> receipt.accounts().stream().anyMatch(ref -> ref.matches(a.number())))
                    .findFirst();
            if (match.isPresent()) {
                checks.add(ok("CUENTA", "Cuenta de destino", "Coincide con la cuenta " + match.get().number() + "."));
            } else {
                boolean holderSeen = expected.accounts().stream()
                        .anyMatch(a -> mentions(receipt.plainText(), a.holder()));
                long different = receipt.accounts().stream().map(ReceiptParser.AccountRef::shown).distinct().count();
                // Seguro que es otra cuenta: se ve la de destino, o se ven dos (origen y destino)
                boolean certain = !holderSeen && (different >= 2
                        || receipt.accounts().stream().anyMatch(ReceiptParser.AccountRef::destination));
                if (certain) {
                    return reject("CUENTA", "La cuenta de destino del comprobante no es la de la tienda. "
                            + "Revisa los datos de la cuenta en esta página.");
                }
                String seen = receipt.accounts().stream().map(ReceiptParser.AccountRef::shown)
                        .distinct().collect(Collectors.joining(", "));
                checks.add(review("CUENTA", "Cuenta de destino", seen.isEmpty()
                        ? "No se leyó ningún número de cuenta."
                        : "No coincide con las cuentas de la tienda (se leyó: " + seen + ")."));
            }
        }

        // ---- valor
        BigDecimal total = expected.total();
        if (receipt.amounts().stream().anyMatch(a -> a.compareTo(total) == 0)) {
            checks.add(ok("VALOR", "Valor", "Aparece $" + total + ", igual al pedido."));
        } else {
            BigDecimal largest = receipt.amounts().stream().max(BigDecimal::compareTo).orElseThrow();
            if (largest.compareTo(BigDecimal.ONE) >= 0 && largest.compareTo(total) < 0) {
                return reject("VALOR", "El comprobante es por $" + largest + " y tu pedido es de $" + total + ".");
            }
            checks.add(review("VALOR", "Valor", "El pedido es de $" + total + " y se leyó $"
                    + receipt.amounts().stream().map(BigDecimal::toPlainString).collect(Collectors.joining(", $"))
                    + "."));
        }

        // ---- fecha
        if (receipt.dates().isEmpty()) {
            checks.add(review("FECHA", "Fecha", "No se leyó la fecha."));
        } else {
            LocalDate latest = receipt.dates().stream().max(LocalDate::compareTo).orElseThrow();
            if (latest.isBefore(expected.orderDate())) {
                return reject("FECHA", "El comprobante es del " + DATE.format(latest) + ", antes de tu pedido ("
                        + DATE.format(expected.orderDate()) + "). Sube el del pago de este pedido.");
            }
            checks.add(latest.isAfter(expected.today())
                    ? review("FECHA", "Fecha", "Se leyó " + DATE.format(latest) + ", una fecha futura.")
                    : ok("FECHA", "Fecha", DATE.format(latest) + ", desde el día del pedido."));
        }

        // ---- número de comprobante (que no esté repetido se comprueba al guardar)
        checks.add(receipt.number() == null
                ? review("NUMERO", "N.º de comprobante", "No se leyó; no se puede saber si ya se usó.")
                : ok("NUMERO", "N.º de comprobante", receipt.number() + ": no se ha usado en otro pedido."));

        return new ReceiptReport(receipt.number(), checks, null, null);
    }

    /** true si al menos dos palabras del titular aparecen en el comprobante (los nombres salen cortados). */
    private static boolean mentions(String text, String holder) {
        return Arrays.stream(ReceiptParser.normalize(holder).split(" "))
                .filter(word -> word.length() >= 4)
                .filter(text::contains)
                .count() >= 2;
    }

    private static ReceiptReport reject(String code, String message) {
        return new ReceiptReport(null, List.of(), message, code);
    }

    private static Check ok(String code, String label, String detail) {
        return new Check(code, label, Status.OK, detail);
    }

    private static Check review(String code, String label, String detail) {
        return new Check(code, label, Status.REVIEW, detail);
    }
}
