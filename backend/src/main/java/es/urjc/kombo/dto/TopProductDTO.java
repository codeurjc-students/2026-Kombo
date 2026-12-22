package es.urjc.kombo.dto;

// One of the best-selling products (or kombos) of a period, with the units sold in it
public record TopProductDTO(
        Long productId,
        String name,
        long units
) {
}
