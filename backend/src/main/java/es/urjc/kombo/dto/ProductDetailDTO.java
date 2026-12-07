package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.util.List;

import es.urjc.kombo.model.Product;

// Detail of a product or combo: ingredients used and, for a combo, its slots (choice groups) with their options
// already resolved and their default products
public record ProductDetailDTO(
        Long id,
        String name,
        BigDecimal price,
        String description,
        String category,
        boolean combo,
        List<ProductIngredientDTO> ingredients,
        List<Product.Size> sizes,
        boolean customizable,
        List<ChoiceGroupDTO> choiceGroups
) {
}
