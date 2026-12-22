package es.urjc.kombo.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonInclude;

// Units sold of one of the best-selling products in a day (date) or in an hour of the day (hour, 0 to 23)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductSalesPointDTO(
        Long productId,
        LocalDate date,
        Integer hour,
        long units
) {

    // Used by the queries of OrderRepository, one for each grouping
    public ProductSalesPointDTO(Long productId, LocalDate date, long units) {
        this(productId, date, null, units);
    }

    public ProductSalesPointDTO(Long productId, Integer hour, long units) {
        this(productId, null, hour, units);
    }
}
