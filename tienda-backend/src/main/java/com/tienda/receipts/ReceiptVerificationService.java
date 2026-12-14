package com.tienda.receipts;

import com.tienda.settings.BankAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Lee un comprobante y lo compara con el pedido y las cuentas de la tienda. */
@Service
@RequiredArgsConstructor
public class ReceiptVerificationService {

    private static final ZoneId ECUADOR = ZoneId.of("America/Guayaquil");

    private final ReceiptTextReader reader;
    private final BankAccountRepository bankAccounts;

    public ReceiptReport analyze(byte[] file, BigDecimal total, Instant orderedAt) {
        var accounts = bankAccounts.findByActiveTrueOrderBySortOrderAscCreatedAtAsc().stream()
                .map(a -> new ReceiptVerifier.Account(a.getAccountNumber(), a.getHolder()))
                .toList();
        var expected = new ReceiptVerifier.Expected(total,
                LocalDate.ofInstant(orderedAt, ECUADOR), LocalDate.now(ECUADOR), accounts);
        return reader.read(file)
                .map(text -> ReceiptVerifier.verify(text, expected))
                .orElseGet(ReceiptVerifier::unreadable);
    }
}
