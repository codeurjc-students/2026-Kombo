package es.urjc.kombo.dto;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.OrderLineChoice;

@Mapper(componentModel = "spring", uses = ProductMapper.class)
public interface OrderLineMapper {

    OrderLineDTO toDTO(OrderLine orderLine);

    @Mapping(target = "productId", source = "product.id")
    OrderLineChoiceDTO toChoiceDTO(OrderLineChoice choice);

    @Mapping(target = "ingredientId", source = "ingredient.id")
    IngredientChangeDTO toChangeDTO(IngredientChange change);
}
