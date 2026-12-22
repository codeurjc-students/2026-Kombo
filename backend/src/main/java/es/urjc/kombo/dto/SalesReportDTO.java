package es.urjc.kombo.dto;

import java.time.LocalDate;
import java.util.List;

// Sales of a period (both days included), without the orders that are not paid or were cancelled. The days or hours
// without sales are not in the lists.
public record SalesReportDTO(
        LocalDate from,
        LocalDate to,
        GroupBy groupBy,
        SalesSummaryDTO summary,
        List<SalesPointDTO> sales,
        List<TopProductDTO> topProducts,
        List<ProductSalesPointDTO> productSales
) {

    // DAY: a bar for each day; HOUR: a bar for each hour of the day, adding up the days of the period
    public enum GroupBy { DAY, HOUR }
}
