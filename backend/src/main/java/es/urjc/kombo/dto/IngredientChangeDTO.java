package es.urjc.kombo.dto;

import es.urjc.kombo.model.IngredientChange;

// A change of the customer in a product of a line: REMOVED (units 0), EXTRA or CHOSEN (with its group)
public record IngredientChangeDTO(
        IngredientChange.Kind kind,
        Long ingredientId,
        String ingredientName,
        int units,
        Long groupId,
        String groupName
) {
}
