package com.tienda.shipping.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ShippingDtos {

    private ShippingDtos() {
    }

    public record CarrierRequest(
            @NotBlank @Size(max = 80) String name,
            @Size(max = 300) String trackingUrl,
            Boolean active
    ) {
    }

    public record CarrierResponse(UUID id, String name, String trackingUrl, boolean active) {
    }

    /** Datos al marcar un pedido como enviado. */
    public record ShipRequest(
            UUID carrierId,
            @Size(max = 80) String trackingNumber,
            /** Enlace de rastreo propio de este pedido (opcional): si viene, manda sobre el enlace general del transportista. */
            @Size(max = 500) @jakarta.validation.constraints.Pattern(regexp = "^(https?://[^ ]+)?$", message = "El enlace de rastreo debe empezar con http:// o https://") String trackingUrl,
            @Size(max = 500) String note
    ) {
    }

    public record TrackingEventRequest(
            @NotBlank @Size(max = 300) String message,
            boolean notifyCustomer
    ) {
    }

    public record TrackingEventResponse(UUID id, String message, Instant createdAt) {
    }

    /** Cuánto cuesta enviar un pedido a un destino (IVA incluido). */
    public record ShippingQuote(BigDecimal cost, String zoneCode, String zoneName, int billedKg) {
    }

    public record ShippingZoneResponse(String code, String name, BigDecimal basePrice, BigDecimal extraKgPrice, int cities) {
    }

    public record ShippingZoneUpdate(
            @NotNull @DecimalMin("0.00") @jakarta.validation.constraints.DecimalMax("999.99") BigDecimal basePrice,
            @NotNull @DecimalMin("0.00") @jakarta.validation.constraints.DecimalMax("999.99") BigDecimal extraKgPrice
    ) {
    }

    /** Lo que ve la clienta (y el administrador) sobre el envío de un pedido. */
    public record TrackingInfo(
            String carrierName,
            String trackingNumber,
            String trackingUrl,
            Instant shippedAt,
            Instant deliveredAt,
            List<TrackingEventResponse> events
    ) {
    }
}
