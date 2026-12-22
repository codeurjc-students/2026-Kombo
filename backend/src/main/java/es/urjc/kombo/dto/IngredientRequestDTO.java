package es.urjc.kombo.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// An ingredient of the inventory created or changed by the administrator: the stock and the alert limit are in the
// unit of the ingredient (units, g, ml, slices...), and the cost is what the restaurant pays for one unit, in euros
public record IngredientRequestDTO(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 20) String unit,
        @Min(0) @Max(1000000) int stock,
        @Min(0) @Max(1000000) int alertLimit,
        @NotNull @DecimalMin("0") @Digits(integer = 4, fraction = 4) BigDecimal unitCost
) {
}
