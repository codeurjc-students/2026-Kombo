package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// A group of ingredients of a product in ProductRequestDTO. The default ingredient must be one of the options and
// maxUnits at least includedUnits (checked by CustomizationService).
public record IngredientGroupRequestDTO(
        @NotBlank @Size(max = 50) String name,
        @Min(0) @Max(10) int includedUnits,
        @Min(1) @Max(10) int maxUnits,
        @NotNull @DecimalMin("0.00") @Digits(integer = 5, fraction = 2) BigDecimal extraPrice,
        @Min(1) @Max(10000) int quantity,
        @NotEmpty @Size(max = 20) List<@NotNull Long> optionIds,
        @NotNull Long defaultIngredientId
) {
}