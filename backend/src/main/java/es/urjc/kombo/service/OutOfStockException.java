package es.urjc.kombo.service;

import java.util.List;

import es.urjc.kombo.model.Ingredient;

// Thrown when there is not enough stock of some ingredients: for an order, or to activate a product. The REST API
// answers 409 Conflict with the names of the ingredients.
public class OutOfStockException extends RuntimeException {

    private final transient List<String> ingredients;

    public OutOfStockException(String message, List<Ingredient> ingredients) {
        super(message + ": " + String.join(", ", ingredients.stream().map(Ingredient::getName).toList()));
        this.ingredients = ingredients.stream().map(Ingredient::getName).toList();
    }

    public List<String> getIngredients() {
        return ingredients;
    }
}
