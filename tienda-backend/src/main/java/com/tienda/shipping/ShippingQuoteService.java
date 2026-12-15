package com.tienda.shipping;

import com.tienda.common.exception.ResourceNotFoundException;
import com.tienda.shipping.dto.ShippingDtos.ShippingQuote;
import com.tienda.shipping.dto.ShippingDtos.ShippingZoneResponse;
import com.tienda.shipping.dto.ShippingDtos.ShippingZoneUpdate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Calcula cuánto cuesta enviar un pedido desde Machala. El precio sale de la zona del destino
 * (paquete de hasta 2 kg + cada kilo adicional) y el peso se estima por las unidades del pedido.
 */
@Service
@RequiredArgsConstructor
public class ShippingQuoteService {

    /** El courier cobra mínimo 2 kg por paquete. */
    static final int MIN_KG = 2;

    private final ShippingZoneRepository zones;
    private final JdbcTemplate jdbc;

    @Value("${app.shipping.item-weight-kg:0.4}")
    private BigDecimal itemWeightKg;

    @Transactional(readOnly = true)
    public ShippingQuote quote(String province, String city, int units) {
        if (province == null || province.isBlank()) {
            throw new IllegalArgumentException("Elige la provincia de entrega");
        }
        int kg = billedKg(units);
        ShippingZone zone = zoneFor(province.trim(), city);
        BigDecimal cost = zone.getBasePrice()
                .add(zone.getExtraKgPrice().multiply(BigDecimal.valueOf(kg - MIN_KG)))
                .setScale(2, RoundingMode.HALF_UP);
        return new ShippingQuote(cost, zone.getCode(), zone.getName(), kg);
    }

    /** Kilos que se cobran: el peso estimado redondeado hacia arriba, con mínimo 2. */
    int billedKg(int units) {
        BigDecimal weight = itemWeightKg.multiply(BigDecimal.valueOf(Math.max(units, 1)));
        return Math.max(MIN_KG, weight.setScale(0, RoundingMode.CEILING).intValue());
    }

    private ShippingZone zoneFor(String province, String city) {
        List<ZoneRow> rows = jdbc.query(
                "SELECT city, zone_code FROM shipping_destinations WHERE province = ?",
                (rs, i) -> new ZoneRow(rs.getString(1), rs.getString(2)), province);
        if (rows.isEmpty()) {
            throw new ResourceNotFoundException("No hacemos envíos a esa provincia: " + province);
        }
        String wanted = normalize(city);
        if (!wanted.isEmpty()) {
            for (ZoneRow row : rows) {
                if (normalize(row.city()).equals(wanted)) {
                    return zone(row.zone());
                }
            }
        }
        // Localidad que no está en la lista: se cobra la zona más cara de esa provincia
        return rows.stream().map(row -> zone(row.zone()))
                .max((a, b) -> a.getBasePrice().compareTo(b.getBasePrice()))
                .orElseThrow();
    }

    private ShippingZone zone(String code) {
        return zones.findById(code).orElseThrow(() -> new ResourceNotFoundException("Zona de envío no encontrada: " + code));
    }

    @Transactional(readOnly = true)
    public List<String> cities(String province) {
        return jdbc.queryForList("SELECT city FROM shipping_destinations WHERE province = ? ORDER BY city", String.class,
                province == null ? "" : province.trim());
    }

    @Transactional(readOnly = true)
    public List<ShippingZoneResponse> listZones() {
        return zones.findAllByOrderBySortOrderAsc().stream().map(z -> {
            Integer count = jdbc.queryForObject("SELECT count(*) FROM shipping_destinations WHERE zone_code = ?", Integer.class, z.getCode());
            return new ShippingZoneResponse(z.getCode(), z.getName(), z.getBasePrice(), z.getExtraKgPrice(), count == null ? 0 : count);
        }).toList();
    }

    @Transactional
    public ShippingZoneResponse updateZone(String code, ShippingZoneUpdate request) {
        ShippingZone zone = zone(code);
        zone.setBasePrice(request.basePrice().setScale(2, RoundingMode.HALF_UP));
        zone.setExtraKgPrice(request.extraKgPrice().setScale(2, RoundingMode.HALF_UP));
        zones.save(zone);
        return listZones().stream().filter(z -> z.code().equals(code)).findFirst().orElseThrow();
    }

    static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String plain = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private record ZoneRow(String city, String zone) {
    }
}
