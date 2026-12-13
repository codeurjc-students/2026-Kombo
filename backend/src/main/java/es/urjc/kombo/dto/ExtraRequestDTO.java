package es.urjc.kombo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// An extra ingredient in PUT /api/v1/admin/extras/{category}
public record ExtraRequestDTO(
        @NotNull Long ingredientId,
        @Min(1) @Max(10000) int quantity,
        @NotNull @DecimalMin("0.00") @Digits(integer = 5, fraction = 2) BigDecimal price,
        @Min(1) @Max(10) int maxUnits
) {
}