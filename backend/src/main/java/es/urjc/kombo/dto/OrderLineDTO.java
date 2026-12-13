package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.util.List;

import es.urjc.kombo.model.Product;

// A line of an order, or of a quote (POST /api/v1/quotes, without id). size and sizeSupplement are null for the
// products without sizes and for the old orders; the unit price already includes the supplement. key identifies the
// line in the cart (product + size + choices + changes sorted), so two equal kombos with different choices are two
// lines. changes: the changes of the customer in the product; customizationSupplement: what they add to the unit
// price, also the ones of the products of a kombo (null for the old orders).
public record OrderLineDTO(
        Long id,
        String key,
        ProductDTO product,
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal subtotal,
        Product.Size size,
        BigDecimal sizeSupplement,
        List<OrderLineChoiceDTO> choices,
        List<IngredientChangeDTO> changes,
        BigDecimal customizationSupplement
) {
}
