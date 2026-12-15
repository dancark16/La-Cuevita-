package com.tienda.shipping;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShippingZoneRepository extends JpaRepository<ShippingZone, String> {

    List<ShippingZone> findAllByOrderBySortOrderAsc();
}
