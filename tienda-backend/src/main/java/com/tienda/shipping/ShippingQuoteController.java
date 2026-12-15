package com.tienda.shipping;

import com.tienda.shipping.dto.ShippingDtos.ShippingQuote;
import com.tienda.shipping.dto.ShippingDtos.ShippingZoneResponse;
import com.tienda.shipping.dto.ShippingDtos.ShippingZoneUpdate;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Cotización pública del envío (la usa el pago) y edición de precios para el administrador. */
@RestController
@RequiredArgsConstructor
public class ShippingQuoteController {

    private final ShippingQuoteService service;

    @GetMapping("/api/store/shipping/quote")
    public ShippingQuote quote(@RequestParam String province,
                               @RequestParam(required = false) String city,
                               @RequestParam(defaultValue = "1") int units) {
        return service.quote(province, city, units);
    }

    @GetMapping("/api/store/shipping/cities")
    public List<String> cities(@RequestParam String province) {
        return service.cities(province);
    }

    @GetMapping("/api/admin/shipping/zones")
    public List<ShippingZoneResponse> zones() {
        return service.listZones();
    }

    @PutMapping("/api/admin/shipping/zones/{code}")
    public ShippingZoneResponse update(@PathVariable String code, @Valid @RequestBody ShippingZoneUpdate request) {
        return service.updateZone(code, request);
    }
}
