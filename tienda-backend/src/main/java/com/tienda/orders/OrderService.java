package com.tienda.orders;

import com.tienda.common.exception.ResourceNotFoundException;
import com.tienda.customers.Address;
import com.tienda.customers.Customer;
import com.tienda.customers.CustomerService;
import com.tienda.inventory.StockReservationService;
import com.tienda.orders.dto.CheckoutRequest;
import com.tienda.orders.dto.OrderItemRequest;
import com.tienda.orders.dto.OrderResponse;
import com.tienda.products.variant.ProductVariant;
import com.tienda.products.variant.ProductVariantRepository;
import com.tienda.products.variant.VariantStatus;
import com.tienda.shipping.ShippingQuoteService;
import com.tienda.users.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerService customerService;
    private final ProductVariantRepository variantRepository;
    private final StockReservationService stockReservation;
    private final CouponRepository couponRepository;
    private final OrderMapper orderMapper;
    private final ShippingQuoteService shippingQuotes;

    @Transactional
    public OrderResponse checkout(CheckoutRequest request, User user) {
        Customer customer = customerService.getOrCreateForUser(user, request.customerProfile());
        if (customer.getPhone() == null || customer.getPhone().isBlank()) {
            throw new IllegalArgumentException("Indica un teléfono (WhatsApp) para coordinar tu pedido");
        }
        DeliveryMethod delivery = "PICKUP".equalsIgnoreCase(request.deliveryMethod()) ? DeliveryMethod.PICKUP : DeliveryMethod.SHIPPING;
        if (delivery == DeliveryMethod.SHIPPING && request.address() == null) {
            throw new IllegalArgumentException("Indica la dirección de entrega o elige retirar en el local");
        }
        Address address = delivery == DeliveryMethod.SHIPPING ? customerService.addAddress(customer, request.address()) : null;

        List<OrderItem> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            ProductVariant variant = variantRepository.findById(itemRequest.variantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Variante no encontrada: " + itemRequest.variantId()));

            if (variant.getStatus() != VariantStatus.ACTIVE) {
                throw new IllegalArgumentException("La variante " + variant.getSku() + " no está disponible");
            }

            // Aparta las unidades para esta clienta mientras paga (se libera si no paga)
            stockReservation.reserve(variant.getId(), variant.getSku(), itemRequest.quantity());

            BigDecimal unitPrice = variant.getPromoPrice() != null ? variant.getPromoPrice() : variant.getPrice();
            BigDecimal itemSubtotal = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity()));

            items.add(OrderItem.builder()
                    .variant(variant)
                    .quantity(itemRequest.quantity())
                    .unitPrice(unitPrice)
                    .subtotal(itemSubtotal)
                    .build());

            subtotal = subtotal.add(itemSubtotal);
        }

        Coupon coupon = null;
        BigDecimal discount = BigDecimal.ZERO;

        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            coupon = resolveCoupon(request.couponCode());
            discount = calculateDiscount(coupon, subtotal);
        }

        // El envío lo calcula el servidor (nunca se confía en un valor que mande el navegador)
        BigDecimal shippingCost = BigDecimal.ZERO;
        if (delivery == DeliveryMethod.SHIPPING) {
            int units = request.items().stream().mapToInt(OrderItemRequest::quantity).sum();
            shippingCost = shippingQuotes.quote(request.address().province(), request.address().city(), units).cost();
        }

        BigDecimal total = subtotal.subtract(discount).max(BigDecimal.ZERO).add(shippingCost);

        Order order = Order.builder()
                .customer(customer)
                .address(address)
                .coupon(coupon)
                .orderNumber(orderRepository.nextOrderNumber())
                .paymentMethod("TRANSFER")
                .status(OrderStatus.PENDING)
                .subtotal(subtotal)
                .discount(discount)
                .total(total)
                .deliveryMethod(delivery)
                .shippingCost(shippingCost)
                .build();

        items.forEach(item -> item.setOrder(order));
        order.setItems(items);

        return orderMapper.toResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(UUID id, User user) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado: " + id));

        assertOwnership(order, user);

        return orderMapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public Order getOwnedOrder(UUID id, User user) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado: " + id));

        assertOwnership(order, user);

        return order;
    }

    @Transactional
    public void markAsPaid(Order order) {
        order.setStatus(OrderStatus.PAID);
        order.setPaidAt(Instant.now());
        orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> findMine(User user, Pageable pageable) {
        if (isAdmin(user)) {
            return orderRepository.findAll(pageable).map(orderMapper::toResponse);
        }

        return customerService.findCustomerIdByUserId(user.getId())
                .map(customerId -> orderRepository.findByCustomerId(customerId, pageable).map(orderMapper::toResponse))
                .orElseGet(() -> Page.empty(pageable));
    }

    @Transactional
    public OrderResponse cancel(UUID id, User user) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado: " + id));

        assertOwnership(order, user);

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStateException(
                    "Solo se puede cancelar un pedido en estado PENDING (actual: " + order.getStatus() + ")");
        }

        order.setStatus(OrderStatus.CANCELLED);
        releaseReservation(order);
        return orderMapper.toResponse(orderRepository.save(order));
    }

    /** Devuelve al inventario disponible las unidades que un pedido pendiente tenía apartadas. */
    @Transactional
    public void releaseReservation(Order order) {
        for (OrderItem item : order.getItems()) {
            stockReservation.release(item.getVariant().getId(), item.getQuantity());
        }
    }

    private Coupon resolveCoupon(String code) {
        Coupon coupon = couponRepository.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Cupón no encontrado: " + code));

        Instant now = Instant.now();
        if (now.isBefore(coupon.getValidFrom()) || now.isAfter(coupon.getValidUntil())) {
            throw new IllegalArgumentException("El cupón " + code + " no está vigente");
        }

        if (coupon.getUsageLimit() != null) {
            long used = orderRepository.countByCouponId(coupon.getId());
            if (used >= coupon.getUsageLimit()) {
                throw new IllegalArgumentException("El cupón " + code + " ya alcanzó su límite de uso");
            }
        }

        return coupon;
    }

    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal rawDiscount = switch (coupon.getDiscountType()) {
            case PERCENTAGE ->
                subtotal.multiply(coupon.getDiscountValue())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            case FIXED ->
                coupon.getDiscountValue();
        };
        return rawDiscount.min(subtotal);
    }

    private void assertOwnership(Order order, User user) {
        if (isAdmin(user)) {
            return;
        }
        boolean owns = order.getCustomer().getUser() != null
                && order.getCustomer().getUser().getId().equals(user.getId());
        if (!owns) {
            throw new ResourceNotFoundException("Pedido no encontrado: " + order.getId());
        }
    }

    private boolean isAdmin(User user) {
        return com.tienda.users.Roles.isPanel(user.getRole().getName());
    }
}
