package es.urjc.kombo.dto;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.service.ChoiceGroupService;
import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.IngredientGroup;

@Mapper(componentModel = "spring", imports = Combo.class)
public interface ProductMapper {

    ProductDTO toBasicDTO(Product product);

    List<ProductDTO> toBasicDTOs(List<Product> products);

    // The options of the slots are resolved by ChoiceGroupService (with allDrinks, the active drinks of this moment)
    @Mapping(target = "combo", expression = "java(product instanceof Combo)")
    @Mapping(target = "ingredients", source = "ingredientUsage")
    @Mapping(target = "choiceGroups", expression = "java(toChoiceGroupDTOs(product, choiceGroupService))")
    @Mapping(target = "ingredientsRemovable", expression = "java(product.hasRemovableIngredients())")
    @Mapping(target = "extras", expression = "java(extras)")
    ProductDetailDTO toDetailDTO(Product product, @Context ChoiceGroupService choiceGroupService,
            @Context List<ExtraDTO> extras);


    // Management of the administrator: also whether it is active and the id of its picture
    @Mapping(target = "combo", expression = "java(product instanceof Combo)")
    @Mapping(target = "imageId", source = "image.id")
    @Mapping(target = "ingredients", source = "ingredientUsage")
    @Mapping(target = "choiceGroups", expression = "java(toChoiceGroupDTOs(product, choiceGroupService))")
    AdminProductDTO toAdminDTO(Product product, @Context ChoiceGroupService choiceGroupService);

    // Customization: the extras of a category and the groups of ingredients of a product
    @Mapping(target = "ingredientId", source = "ingredient.id")
    @Mapping(target = "name", source = "ingredient.name")
    @Mapping(target = "unit", source = "ingredient.unit")
    ExtraDTO toExtraDTO(CategoryExtra extra);

    List<ExtraDTO> toExtraDTOs(List<CategoryExtra> extras);

    IngredientGroupDTO toIngredientGroupDTO(IngredientGroup group);

    IngredientReferenceDTO toIngredientReferenceDTO(Ingredient ingredient);

    // Converts the ingredients map (ingredient -> quantity) into a list sorted by name
    default List<ProductIngredientDTO> toIngredientDTOs(Map<Ingredient, Integer> ingredients) {
        return ingredients.entrySet().stream()
                .map(entry -> new ProductIngredientDTO(entry.getKey().getId(), entry.getKey().getName(),
                        entry.getKey().getUnit(), entry.getValue()))
                .sorted(Comparator.comparing(ProductIngredientDTO::name))
                .toList();
    }

    // Slots of a kombo in the order they were created; empty for a normal product
    default List<ChoiceGroupDTO> toChoiceGroupDTOs(Product product, ChoiceGroupService choiceGroupService) {
        if (!(product instanceof Combo combo)) {
            return List.of();
        }
        return combo.getChoiceGroups().stream()
                .map(group -> new ChoiceGroupDTO(group.getId(), group.getName(), group.getNumberOfChoices(),
                        group.isAllDrinks(), toBasicDTOs(choiceGroupService.optionsOf(group)),
                        toBasicDTO(group.getDefaultProduct())))
                .toList();
    }
}
