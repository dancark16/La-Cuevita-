package com.tienda.orders;

import com.tienda.orders.dto.OrderResponse;
import com.tienda.security.CustomUserDetails;
import com.tienda.receipts.ReceiptReport;
import com.tienda.receipts.ReceiptVerificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

/** Comprobante de transferencia de un pedido, desde el lado de la clienta. */
@RestController
@RequestMapping("/api/orders/{id}/receipt")
@RequiredArgsConstructor
@Slf4j
public class OrderReceiptController {

    private final OrderTransferService transferService;
    private final ReceiptVerificationService verification;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OrderResponse upload(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal CustomUserDetails principal) {
        // La lectura tarda unos segundos: se hace fuera de la transacción para no retener la base
        OrderTransferService.ReceiptContext order = transferService.receiptContext(id, principal.getUser());
        ReceiptReport report = verification.analyze(bytesOf(file), order.total(), order.createdAt());
        if (report.rejected()) {
            log.info("Comprobante rechazado en el pedido #{} por {}", order.orderNumber(), report.rejectedBy());
            throw new IllegalArgumentException(report.rejection());
        }
        return transferService.attachReceipt(id, file, principal.getUser(), report);
    }

    private static byte[] bytesOf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Sube la captura o el PDF del comprobante.");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer el archivo.");
        }
    }

    @GetMapping
    public ResponseEntity<Resource> download(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        OrderTransferService.ReceiptFile receipt = transferService.receiptOf(id, principal.getUser());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(receipt.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(new FileSystemResource(receipt.path()));
    }
}
