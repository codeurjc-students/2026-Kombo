package es.urjc.kombo.dto;

import java.math.BigDecimal;

// Summary of the paid orders of a period: income (what the customers paid), expenses (cost of the ingredients used)
// and profit (income - expenses)
public record SalesSummaryDTO(
        long orders,
        BigDecimal income,
        BigDecimal expenses,
        BigDecimal profit
) {
}
