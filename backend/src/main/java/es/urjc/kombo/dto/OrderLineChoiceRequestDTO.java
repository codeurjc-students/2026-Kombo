package es.urjc.kombo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

// A product chosen for a slot (choice group) of a kombo, in OrderLineRequestDTO, and the changes of the customer in
// it (null: no changes)
public record OrderLineChoiceRequestDTO(
        @NotNull Long groupId,
        @NotNull Long productId,
        @Valid CustomizationRequestDTO customization
) {

    // A product chosen without changes
    public OrderLineChoiceRequestDTO(Long groupId, Long productId) {
        this(groupId, productId, null);
    }
}
