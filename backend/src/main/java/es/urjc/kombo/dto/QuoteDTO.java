package es.urjc.kombo.dto;

import java.math.BigDecimal;
import java.util.List;

// Answer of POST /api/v1/quotes: the lines with the current prices (not saved, so without id), their sum and the warnings (in Spanish, shown to
// the customer) for the products that are no longer on the menu and the choices replaced by the default ones
public record QuoteDTO(
        List<OrderLineDTO> lines,
        BigDecimal subtotal,
        List<String> warnings
) {
}
