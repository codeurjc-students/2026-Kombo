package es.urjc.kombo.dto;

// An ingredient that the customer can choose: only its id and name
public record IngredientReferenceDTO(
    Long id,
    String name
){
}
