package es.urjc.kombo.dto;

import java.math.BigDecimal;

// Delivery cost of home deliveries, the subtotal from which delivery is free, the percentage of the total that
// the restaurant keeps when a customer cancels a paid order that is already ready, and the size supplements
public record SettingsDTO(
        BigDecimal deliveryCost,
        BigDecimal freeDeliveryThreshold,
        int cancellationFeePercent,
        // Supplements of the medium and large sizes (the small size has none)
        BigDecimal mediumSupplement,
        BigDecimal largeSupplement
) {
}
