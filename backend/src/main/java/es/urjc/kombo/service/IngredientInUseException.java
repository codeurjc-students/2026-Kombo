package es.urjc.kombo.service;

import java.util.List;
import java.util.stream.Stream;

import es.urjc.kombo.dto.ProductReferenceDTO;

// Thrown when an ingredient cannot be deleted because products use it (in their recipe or in a group of ingredients)
// or it is an extra of a category; the REST API answers 409 Conflict with the products and the categories
public class IngredientInUseException extends RuntimeException {

    private final transient List<ProductReferenceDTO> products;
    private final transient List<String> categories;

    public IngredientInUseException(List<ProductReferenceDTO> products, List<String> categories) {
        super("The ingredient is used by products or extras: " + String.join(", ",
                Stream.concat(products.stream().map(ProductReferenceDTO::name), categories.stream())
                        .toList()));
        this.products = List.copyOf(products);
        this.categories = List.copyOf(categories);
    }

    public List<ProductReferenceDTO> getProducts() {
        return products;
    }

    public List<String> getCategories() {
        return categories;
    }
}
