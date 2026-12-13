package es.urjc.kombo.dto;

import java.util.List;

import es.urjc.kombo.model.Product;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// A product of the cart and its units. The price is not sent (and is ignored if it is): the server calculates it.
// size: only for the products with sizes (SMALL when it is not sent). choices: the products chosen in the slots of
// a kombo (the default products of the slots that are not sent). customization: the changes of the customer in the
// product (null: no changes).
public record OrderLineRequestDTO(
        @NotNull Long productId,
        @Min(1) @Max(99) int quantity,
        Product.Size size,
        @Size(max = 20) List<@Valid @NotNull OrderLineChoiceRequestDTO> choices,
        @Valid CustomizationRequestDTO customization
) {

    // A line without size or choices (the format of the orders placed before they existed)
    public OrderLineRequestDTO(Long productId, int quantity) {
        this(productId, quantity, null, null, null);
    }

    // A line without customization
    public OrderLineRequestDTO(Long productId, int quantity, Product.Size size,
            List<OrderLineChoiceRequestDTO> choices) {
        this(productId, quantity, size, choices, null);
    }
}
