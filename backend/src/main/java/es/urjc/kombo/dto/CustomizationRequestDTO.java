package es.urjc.kombo.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// What the customer changes in a product: the ingredients removed and the ingredients added (extras of its category
// and the ingredients chosen in its groups). A line without customization (null) gets the default ingredients of the
// groups; with a customization, a group without added ingredients has none.
public record CustomizationRequestDTO(
        @Size(max = 30) List<@NotNull Long> removedIngredientIds,
        @Size(max = 30) List<@Valid @NotNull AddedIngredientRequestDTO> added
) {
}
