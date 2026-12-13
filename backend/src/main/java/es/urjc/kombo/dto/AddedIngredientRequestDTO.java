package es.urjc.kombo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// An ingredient added to a product in CustomizationRequestDTO: an extra of its category (groupId null) or an
// ingredient chosen in one of its groups (groupId of the group), and how many units
public record AddedIngredientRequestDTO(
        Long groupId,
        @NotNull Long ingredientId,
        @Min(1) @Max(10) int units
) {
}
