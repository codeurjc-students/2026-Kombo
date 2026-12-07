package es.urjc.kombo.dto;

// A product chosen for a slot of a kombo, with the names it had when it was chosen
public record OrderLineChoiceDTO(
        Long groupId,
        String groupName,
        Long productId,
        String productName
) {
}
