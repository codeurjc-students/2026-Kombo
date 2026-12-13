package es.urjc.kombo.dto;

import java.math.BigDecimal;

// An extra ingredient of a category: the price of each unit added, the most units that can be added and what each
// unit uses of the ingredient (in its unit)
public record ExtraDTO(
        Long ingredientId,
        String name,
        String unit,
        int quantity,
        BigDecimal price,
        int maxUnits
) {
}