package com.tienda.orders.dto;

import com.tienda.customers.dto.AddressRequest;
import com.tienda.customers.dto.CustomerProfileRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CheckoutRequest(
        @Valid
        CustomerProfileRequest customerProfile,
        /** Solo se pide cuando el pedido se envía; al retirar en el local va vacío. */
        @Valid
        AddressRequest address,
        /** PICKUP (retira en el local) o SHIPPING (envío). Sin dato se toma como envío. */
        String deliveryMethod,
        @NotEmpty
        @Valid
        List<OrderItemRequest> items,
        String couponCode
        ) {

}
