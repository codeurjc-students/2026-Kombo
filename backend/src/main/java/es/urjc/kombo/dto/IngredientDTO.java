package es.urjc.kombo.dto;

import java.math.BigDecimal;

public record IngredientDTO(
        Long id,
        String name,
        String unit,
        int stock,
        int alertLimit,
        boolean lowStock,
        BigDecimal unitCost
) {
}
