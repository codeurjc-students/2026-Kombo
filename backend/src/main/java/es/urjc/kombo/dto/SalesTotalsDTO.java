package es.urjc.kombo.dto;

import java.math.BigDecimal;

// Number of paid orders of a period and the sum of their totals
public record SalesTotalsDTO(
        long orders,
        BigDecimal income
) {
}
