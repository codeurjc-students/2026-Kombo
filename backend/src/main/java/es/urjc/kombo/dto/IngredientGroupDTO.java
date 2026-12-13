package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.util.List;

// A group of ingredients to choose in a product (for example the syrup of an ice cream), with its options sorted by
// name and its default ingredient
public record IngredientGroupDTO(
        Long id,
        String name,
        int includedUnits,
        int maxUnits,
        BigDecimal extraPrice,
        int quantity,
        List<IngredientReferenceDTO> options,
        IngredientReferenceDTO defaultIngredient
) {
}