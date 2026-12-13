package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.util.List;

import es.urjc.kombo.model.Product;

// sizes: the sizes the customer can choose (empty for the products without sizes). customizable: a kombo with groups
// or a product that can be customized, which is added to the cart from the customization screen.
public record ProductDTO(
        Long id,
        String name,
        BigDecimal price,
        String description,
        String category,
        List<Product.Size> sizes,
        boolean customizable
) {
}