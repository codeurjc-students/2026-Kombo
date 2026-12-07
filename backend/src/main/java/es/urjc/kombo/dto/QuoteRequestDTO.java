package es.urjc.kombo.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Body of POST /api/v1/quotes: the lines of a cart (or of a past order to repeat) to price
public record QuoteRequestDTO(
        @NotEmpty @Size(max = 50) List<@Valid @NotNull OrderLineRequestDTO> lines
) {
}
