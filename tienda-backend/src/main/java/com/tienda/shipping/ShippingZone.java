package com.tienda.shipping;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/** Una zona de precio de envío: valor del paquete de hasta 2 kg y de cada kilo adicional (IVA incluido). */
@Entity
@Table(name = "shipping_zones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShippingZone {

    @Id
    @Column(length = 20)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "extra_kg_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal extraKgPrice;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
