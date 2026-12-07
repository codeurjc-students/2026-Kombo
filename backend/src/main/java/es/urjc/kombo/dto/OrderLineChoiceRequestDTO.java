package es.urjc.kombo.dto;

import jakarta.validation.constraints.NotNull;

// A product chosen for a slot (choice group) of a kombo, in OrderLineRequestDTO
public record OrderLineChoiceRequestDTO(
        @NotNull Long groupId,
        @NotNull Long productId
) {
}
