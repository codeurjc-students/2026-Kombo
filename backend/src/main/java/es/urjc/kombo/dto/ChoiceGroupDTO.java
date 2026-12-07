package es.urjc.kombo.dto;

import java.util.List;

// A slot of a kombo with its options already resolved (with allDrinks, the active drinks of this moment) sorted by
// name, and its default product
public record ChoiceGroupDTO(
        Long id,
        String name,
        int numberOfChoices,
        boolean allDrinks,
        List<ProductDTO> options,
        ProductDTO defaultProduct
) {
}
