package es.urjc.kombo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// An ingredient of the inventory created or changed by the administrator: the stock and the alert limit are in the
// unit of the ingredient (units, g, ml, slices...)
public record IngredientRequestDTO(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 20) String unit,
        @Min(0) @Max(1000000) int stock,
        @Min(0) @Max(1000000) int alertLimit
) {
}
