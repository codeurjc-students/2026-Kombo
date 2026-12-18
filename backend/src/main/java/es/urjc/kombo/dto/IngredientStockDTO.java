package es.urjc.kombo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// The stock left of an ingredient, written by the administrator in the inventory (PATCH)
public record IngredientStockDTO(
        @NotNull @Min(0) @Max(1000000) Integer stock
) {
}
