package es.urjc.kombo.dto;

import java.util.List;

// A product chosen for a slot of a kombo, with the names it had when it was chosen, and the changes of the customer
// in it
public record OrderLineChoiceDTO(
        Long groupId,
        String groupName,
        Long productId,
        String productName,
        List<IngredientChangeDTO> changes
) {
}
