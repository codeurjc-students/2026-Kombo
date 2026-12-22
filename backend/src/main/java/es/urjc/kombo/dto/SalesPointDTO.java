package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonInclude;

// Paid orders and money of a bar of the sales chart: a day (date) or an hour of the day (hour, 0 to 23). Only the one
// of the grouping of the report is sent.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SalesPointDTO(
        LocalDate date,
        Integer hour,
        long orders,
        BigDecimal income
) {

    // Used by the queries of OrderRepository, one for each grouping
    public SalesPointDTO(LocalDate date, long orders, BigDecimal income) {
        this(date, null, orders, income);
    }

    public SalesPointDTO(Integer hour, long orders, BigDecimal income) {
        this(null, hour, orders, income);
    }
}
