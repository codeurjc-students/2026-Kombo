package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import es.urjc.kombo.dto.AddedIngredientRequestDTO;
import es.urjc.kombo.dto.CustomizationRequestDTO;
import es.urjc.kombo.dto.ExtraDTO;
import es.urjc.kombo.dto.ExtraRequestDTO;
import es.urjc.kombo.dto.IngredientGroupRequestDTO;
import es.urjc.kombo.dto.ProductMapper;
import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.IngredientGroup;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.IngredientRepository;

@ExtendWith(MockitoExtension.class)
class CustomizationServiceTest {

    @Mock
    private CategoryExtraRepository categoryExtraRepository;

    @Mock
    private IngredientRepository ingredientRepository;

    private CustomizationService customizationService;

    private final Ingredient bacon = withId(new Ingredient("Bacon", "lonchas", 10, 2), 1);
    private final Ingredient cheese = withId(new Ingredient("Queso cheddar", "lonchas", 10, 2), 2);

    @BeforeEach
    void setUp() {
        customizationService = new CustomizationService(categoryExtraRepository, ingredientRepository,
                Mappers.getMapper(ProductMapper.class));
    }

    @Test
    void theAdministratorReplacesTheExtrasOfACategory() {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(bacon));
        when(ingredientRepository.findById(2L)).thenReturn(Optional.of(cheese));
        when(categoryExtraRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<ExtraDTO> extras = customizationService.replaceExtras("Burgers", List.of(
                new ExtraRequestDTO(1L, 1, new BigDecimal("1.00"), 2),
                new ExtraRequestDTO(2L, 1, new BigDecimal("0.80"), 3)));

        assertThat(extras).extracting(ExtraDTO::name, ExtraDTO::price, ExtraDTO::maxUnits)
                .containsExactly(tuple("Bacon", new BigDecimal("1.00"), 2),
                        tuple("Queso cheddar", new BigDecimal("0.80"), 3));
        // The old extras of the category are deleted first
        verify(categoryExtraRepository).deleteByCategory("Burgers");
    }

    @Test
    void onlyTheCustomizableCategoriesHaveExtras() {
        assertThatThrownBy(() -> customizationService.replaceExtras("Drinks", List.of()))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("category: Drinks has no extras (only Burgers)");
        verify(categoryExtraRepository, never()).deleteByCategory("Drinks");
    }

    @Test
    void anExtraNeedsAnIngredientThatExistsOnlyOnce() {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(bacon));
        when(ingredientRepository.findById(99L)).thenReturn(Optional.empty());
        ExtraRequestDTO baconExtra = new ExtraRequestDTO(1L, 1, BigDecimal.ONE, 2);

        assertThatThrownBy(() -> customizationService.replaceExtras("Burgers", List.of(baconExtra, baconExtra)))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("extras[1].ingredientId: ingredient 1 is repeated");
        assertThatThrownBy(() -> customizationService.replaceExtras("Burgers",
                List.of(new ExtraRequestDTO(99L, 1, BigDecimal.ONE, 2))))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("extras[0].ingredientId: ingredient 99 does not exist");
    }

    @Test
    void aGroupOfIngredientsNeedsItsDefaultAmongItsOptionsAndEnoughUnits() {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(bacon));

        assertThatThrownBy(() -> customizationService.createGroups(List.of(group(2, 1, List.of(1L), 1L))))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("ingredientGroups[0].maxUnits: must be at least the included units");
        assertThatThrownBy(() -> customizationService.createGroups(List.of(group(1, 2, List.of(1L), 2L))))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("ingredientGroups[0].defaultIngredientId: must be one of the options");
        assertThatThrownBy(() -> customizationService.createGroups(List.of(group(1, 2, List.of(1L, 1L), 1L))))
                .isInstanceOf(InvalidProductException.class)
                .hasMessage("ingredientGroups[0].optionIds: ingredient 1 is repeated");
        assertThat(customizationService.createGroups(null)).isEmpty();
    }

    // Only the units above the included ones are paid
    @Test
    void aGroupChargesTheUnitsAboveTheIncludedOnes() {
        IngredientGroup syrup = new IngredientGroup("Sirope", 1, 3, new BigDecimal("0.50"), 30, List.of(bacon),
                bacon);

        assertThat(syrup.supplementFor(0)).isEqualByComparingTo("0");
        assertThat(syrup.supplementFor(1)).isEqualByComparingTo("0");
        assertThat(syrup.supplementFor(3)).isEqualByComparingTo("1.00");
    }

    // The customer's changes: what the product allows at this moment, and their price

    private final Ingredient onion = withId(new Ingredient("Cebolla", "g", 100, 10), 3);
    private final Ingredient chocolate = withId(new Ingredient("Sirope de chocolate", "ml", 100, 10), 4);
    private final Ingredient caramel = withId(new Ingredient("Sirope de caramelo", "ml", 100, 10), 5);
    private final List<String> warnings = new ArrayList<>();

    private Product burger() {
        Product burger = withId(new Product("Hamburguesa", new BigDecimal("8.00"), null, "Burgers"), 1);
        burger.addIngredient(onion, 20);
        burger.addIngredient(cheese, 1);
        when(categoryExtraRepository.findByCategoryOrderByIngredientName("Burgers"))
                .thenReturn(List.of(new CategoryExtra("Burgers", bacon, 1, new BigDecimal("1.00"), 2)));
        return burger;
    }

    private Product sundae() {
        Product sundae = withId(new Product("Sundae", new BigDecimal("3.50"), null, "Desserts"), 2);
        sundae.addIngredientGroup(withId(new IngredientGroup("Sirope", 1, 3, new BigDecimal("0.50"), 30,
                List.of(chocolate, caramel), chocolate), 7));
        return sundae;
    }

    @Test
    void aBurgerWithoutAnIngredientAndWithExtrasPaysTheExtras() {
        CustomizationService.Customization customization = customizationService.resolve(burger(),
                new CustomizationRequestDTO(List.of(3L), List.of(new AddedIngredientRequestDTO(null, 1L, 2))),
                false, warnings);

        assertThat(customization.changes()).extracting(IngredientChange::getKind, IngredientChange::getIngredientName,
                IngredientChange::getUnits).containsExactly(tuple(IngredientChange.Kind.REMOVED, "Cebolla", 0),
                        tuple(IngredientChange.Kind.EXTRA, "Bacon", 2));
        assertThat(customization.supplement()).isEqualByComparingTo("2.00");
    }

    @Test
    void aWrongChangeIsA400InAnOrderAndIsLeftOutInAQuote() {
        Product burger = burger();
        CustomizationRequestDTO notInTheBurger = new CustomizationRequestDTO(List.of(99L), null);
        CustomizationRequestDTO tooMuchBacon = new CustomizationRequestDTO(null,
                List.of(new AddedIngredientRequestDTO(null, 1L, 3)));

        assertThatThrownBy(() -> customizationService.resolve(burger, notInTheBurger, false, warnings))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("customization.removedIngredientIds: ingredient 99 cannot be removed from product 1");
        assertThatThrownBy(() -> customizationService.resolve(burger, tooMuchBacon, false, warnings))
                .isInstanceOf(InvalidOrderException.class);

        CustomizationService.Customization repaired = customizationService.resolve(burger, tooMuchBacon, true,
                warnings);
        assertThat(repaired.changes()).isEmpty();
        assertThat(repaired.supplement()).isEqualByComparingTo("0");
        assertThat(warnings).containsExactly("Un extra de «Hamburguesa» ya no está disponible: no se ha añadido.");
    }

    @Test
    void aGroupHasItsDefaultWithoutChangesAndPaysTheUnitsAboveTheIncludedOnes() {
        Product sundae = sundae();

        CustomizationService.Customization defaults = customizationService.resolve(sundae, null, false, warnings);
        assertThat(defaults.changes()).extracting(IngredientChange::getIngredientName, IngredientChange::getUnits)
                .containsExactly(tuple("Sirope de chocolate", 1));
        assertThat(defaults.supplement()).isEqualByComparingTo("0");

        // 3 units with 1 included: 2 × 0,50 €
        CustomizationService.Customization chosen = customizationService.resolve(sundae,
                new CustomizationRequestDTO(null, List.of(new AddedIngredientRequestDTO(7L, 5L, 2),
                        new AddedIngredientRequestDTO(7L, 4L, 1))), false, warnings);
        assertThat(chosen.changes()).extracting(IngredientChange::getGroupName, IngredientChange::getIngredientName,
                IngredientChange::getUnits).containsExactly(tuple("Sirope", "Sirope de caramelo", 2),
                        tuple("Sirope", "Sirope de chocolate", 1));
        assertThat(chosen.supplement()).isEqualByComparingTo("1.00");

        // Without syrup: a customization that sends nothing for the group
        assertThat(customizationService.resolve(sundae, new CustomizationRequestDTO(List.of(), List.of()), false,
                warnings).changes()).isEmpty();
    }

    @Test
    void aGroupCannotHaveMoreUnitsThanItsMostOrOtherIngredients() {
        Product sundae = sundae();
        CustomizationRequestDTO tooMany = new CustomizationRequestDTO(null,
                List.of(new AddedIngredientRequestDTO(7L, 5L, 4)));
        CustomizationRequestDTO notAnOption = new CustomizationRequestDTO(null,
                List.of(new AddedIngredientRequestDTO(7L, 1L, 1)));

        assertThatThrownBy(() -> customizationService.resolve(sundae, tooMany, false, warnings))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("customization.added: group 'Sirope' has at most 3 units");
        assertThatThrownBy(() -> customizationService.resolve(sundae, notAnOption, false, warnings))
                .isInstanceOf(InvalidOrderException.class);
        // When repairing, the group gets its default
        assertThat(customizationService.resolve(sundae, tooMany, true, warnings).changes())
                .extracting(IngredientChange::getIngredientName).containsExactly("Sirope de chocolate");
    }

    @Test
    void aProductThatCannotBeCustomizedRejectsChanges() {
        Product cola = withId(new Product("Cola", new BigDecimal("2.20"), null, "Drinks"), 3);
        CustomizationRequestDTO request = new CustomizationRequestDTO(List.of(1L), null);

        assertThatThrownBy(() -> customizationService.resolve(cola, request, false, warnings))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("customization: product 3 cannot be customized");
        assertThat(customizationService.resolve(cola, null, false, warnings).changes()).isEmpty();
    }

    private static IngredientGroupRequestDTO group(int included, int max, List<Long> optionIds, Long defaultId) {
        return new IngredientGroupRequestDTO("Grupo", included, max, BigDecimal.ONE, 10, optionIds, defaultId);
    }

    private static <T> T withId(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
