package com.tienda.orders;

import com.tienda.orders.dto.AdminOrderSummary;
import com.tienda.orders.dto.OrderNoteRequest;
import com.tienda.orders.dto.OrderResponse;
import com.tienda.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderTransferService service;
    private final com.tienda.invoices.InvoiceEmailService invoiceEmailService;

    @GetMapping
    public Page<AdminOrderSummary> search(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.search(status, q, pageable);
    }

    @GetMapping("/stats")
    public Map<OrderStatus, Long> stats() {
        return service.stats();
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<Resource> receipt(@PathVariable UUID id,
                                            @AuthenticationPrincipal CustomUserDetails principal) {
        OrderTransferService.ReceiptFile receipt = service.receiptOf(id, principal.getUser());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(receipt.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(new FileSystemResource(receipt.path()));
    }

    @PostMapping("/{id}/confirm-payment")
    public OrderResponse confirmPayment(@PathVariable UUID id,
                                        @AuthenticationPrincipal CustomUserDetails principal) {
        return service.confirmPayment(id, principal.getUser());
    }

    @PostMapping("/{id}/reject-receipt")
    public OrderResponse rejectReceipt(@PathVariable UUID id, @Valid @RequestBody OrderNoteRequest request) {
        return service.rejectReceipt(id, request.note());
    }

    @PostMapping("/{id}/ship")
    public OrderResponse ship(@PathVariable UUID id,
            @Valid @RequestBody com.tienda.shipping.dto.ShippingDtos.ShipRequest request) {
        return service.ship(id, request);
    }

    @PostMapping("/{id}/tracking-events")
    public OrderResponse addTrackingEvent(@PathVariable UUID id,
            @Valid @RequestBody com.tienda.shipping.dto.ShippingDtos.TrackingEventRequest request) {
        return service.addTrackingEvent(id, request.message(), request.notifyCustomer());
    }

    @DeleteMapping("/{id}/tracking-events/{eventId}")
    public OrderResponse deleteTrackingEvent(@PathVariable UUID id, @PathVariable UUID eventId) {
        return service.deleteTrackingEvent(id, eventId);
    }

    @PostMapping("/{id}/deliver")
    public OrderResponse deliver(@PathVariable UUID id) {
        return service.deliver(id);
    }

    /** Lo que la revisión automática leyó en el comprobante. */
    @GetMapping(value = "/{id}/receipt-check", produces = org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
    public org.springframework.http.ResponseEntity<String> receiptCheck(@PathVariable UUID id) {
        String check = service.receiptCheckOf(id);
        return check == null
                ? org.springframework.http.ResponseEntity.noContent().build()
                : org.springframework.http.ResponseEntity.ok(check);
    }

    /** Borra el pedido por completo y devuelve su stock; solo super administrador. */
    @DeleteMapping("/{id}")
    public org.springframework.http.ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    /** Reenvía la factura por correo a la clienta. */
    @PostMapping("/{id}/invoice/email")
    public org.springframework.http.ResponseEntity<Void> resendInvoice(@PathVariable UUID id) {
        invoiceEmailService.send(id);
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable UUID id, @Valid @RequestBody OrderNoteRequest request) {
        return service.cancel(id, request.note());
    }
}
