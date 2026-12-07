package es.urjc.kombo.dto;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// A slot of a kombo in ComboRequestDTO: its name, how many products the customer chooses, its options (ids of
// active products that are not kombos, at least 1; with a single option the slot works as a fixed product) or
// allDrinks (every active drink; optionIds is then ignored), and the default product, which must be one of the
// options. Checked in ChoiceGroupService.
public record ChoiceGroupRequestDTO(
        @NotBlank @Size(max = 50) String name,
        @Min(1) @Max(5) int numberOfChoices,
        boolean allDrinks,
        @Size(max = 50) List<@NotNull Long> optionIds,
        @NotNull Long defaultProductId
) {
}
