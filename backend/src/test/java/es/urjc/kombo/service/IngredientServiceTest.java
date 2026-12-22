package es.urjc.kombo.service;

import static es.urjc.kombo.service.TestProducts.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import es.urjc.kombo.dto.IngredientDTO;
import es.urjc.kombo.dto.IngredientMapper;
import es.urjc.kombo.dto.IngredientRequestDTO;
import es.urjc.kombo.dto.ProductReferenceDTO;
import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.ChoiceGroup;
import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.IngredientGroup;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.OrderLineChoice;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.ComboRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.ProductRepository;

// Inventory: what an order uses of each ingredient (with the changes of the customer), the stock checks and the
// management of the ingredients, with the repositories mocked
@ExtendWith(MockitoExtension.class)
class IngredientServiceTest {

    @Mock
    private IngredientRepository ingredientRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ComboRepository comboRepository;

    @Mock
    private CategoryExtraRepository categoryExtraRepository;

    private IngredientService ingredientService;

    private final Ingredient bread = withId(new Ingredient("Pan de hamburguesa", "unidades", 10, 3), 1);
    private final Ingredient beef = withId(new Ingredient("Carne de vacuno", "unidades", 10, 3), 2);
    private final Ingredient lettuce = withId(new Ingredient("Lechuga", "g", 100, 20), 3);
    private final Ingredient bacon = withId(new Ingredient("Bacon", "lonchas", 10, 3), 4);
    private final Ingredient cola = withId(new Ingredient("Lata de cola", "unidades", 10, 3), 5);
    private final Ingredient chocolate = withId(new Ingredient("Sirope de chocolate", "ml", 100, 20), 6);
    private final Ingredient iceCream = withId(new Ingredient("Helado", "g", 1000, 100), 7);

    private Product burger;

    @BeforeEach
    void setUp() {
        ingredientService = new IngredientService(ingredientRepository, productRepository, comboRepository,
                categoryExtraRepository, Mappers.getMapper(IngredientMapper.class));
        burger = withId(new Product("Hamburguesa", new BigDecimal("8.50"), null, "Burgers"), 1);
        burger.addIngredient(bread, 1);
        burger.addIngredient(beef, 1);
        burger.addIngredient(lettuce, 20);
        lenient().when(categoryExtraRepository.findByCategoryOrderByIngredientName("Burgers"))
                .thenReturn(List.of(new CategoryExtra("Burgers", bacon, 2, new BigDecimal("1.00"), 3)));
    }

    @Test
    void aLineUsesTheRecipeOfTheProductForEachUnit() {
        Map<Ingredient, Integer> usage = ingredientService.usageOf(List.of(new OrderLine(burger, 3)));

        assertThat(usage).containsOnly(Map.entry(bread, 3), Map.entry(beef, 3), Map.entry(lettuce, 60));
    }

    @Test
    void theRemovedIngredientsAreNotUsedAndTheExtrasAre() {
        // Without lettuce and with 2 units of bacon (2 slices each)
        OrderLine line = new OrderLine(burger, 2, null, null, List.of(),
                List.of(IngredientChange.removed(lettuce), IngredientChange.extra(bacon, 2)), new BigDecimal("2.00"));

        Map<Ingredient, Integer> usage = ingredientService.usageOf(List.of(line));

        assertThat(usage).containsOnly(Map.entry(bread, 2), Map.entry(beef, 2), Map.entry(bacon, 8));
    }

    @Test
    void theIngredientsChosenInAGroupUseTheQuantityOfTheGroup() {
        Product sundae = withId(new Product("Helado", new BigDecimal("2.50"), null, "Desserts"), 2);
        sundae.addIngredient(iceCream, 150);
        IngredientGroup syrup = withId(new IngredientGroup("Sirope", 1, 2, new BigDecimal("0.50"), 30,
                List.of(chocolate), chocolate), 9);
        sundae.addIngredientGroup(syrup);
        OrderLine line = new OrderLine(sundae, 1, null, null, List.of(),
                List.of(IngredientChange.chosen(syrup, chocolate, 2)), new BigDecimal("0.50"));

        assertThat(ingredientService.usageOf(List.of(line)))
                .containsOnly(Map.entry(iceCream, 150), Map.entry(chocolate, 60));
    }

    @Test
    void aKomboUsesTheProductsChosenInItsSlotsWithTheirChanges() {
        Product drink = withId(new Product("Cola", new BigDecimal("2.20"), null, "Drinks"), 3);
        drink.addIngredient(cola, 1);
        ChoiceGroup burgerSlot = withId(new ChoiceGroup("Hamburguesa", 1, false, List.of(burger), burger), 10);
        ChoiceGroup drinkSlot = withId(new ChoiceGroup("Bebida", 1, true, List.of(), drink), 11);
        Combo combo = withId(new Combo("Kombo", new BigDecimal("10.50"), null, "Combos"), 20);
        combo.addChoiceGroup(burgerSlot);
        combo.addChoiceGroup(drinkSlot);
        OrderLine line = new OrderLine(combo, 2, null, null, List.of(
                new OrderLineChoice(burgerSlot, burger, List.of(IngredientChange.removed(lettuce)), BigDecimal.ZERO),
                new OrderLineChoice(drinkSlot, drink)));

        assertThat(ingredientService.usageOf(List.of(line)))
                .containsOnly(Map.entry(bread, 2), Map.entry(beef, 2), Map.entry(cola, 2));
    }

    // Without lettuce and with an extra of bacon: bread 0.25 + beef 1.10 + 2 slices of bacon at 0.18, for one unit
    @Test
    void theCostOfALineIsTheOneOfItsIngredientsForOneUnit() {
        bread.setUnitCost(new BigDecimal("0.25"));
        beef.setUnitCost(new BigDecimal("1.10"));
        lettuce.setUnitCost(new BigDecimal("0.003"));
        bacon.setUnitCost(new BigDecimal("0.18"));
        OrderLine line = new OrderLine(burger, 3, null, null, List.of(),
                List.of(IngredientChange.removed(lettuce), IngredientChange.extra(bacon, 1)), new BigDecimal("1.00"));

        assertThat(ingredientService.unitCostOf(line)).isEqualByComparingTo("1.71");
        assertThat(ingredientService.unitCostOf(new OrderLine(burger, 1))).isEqualByComparingTo("1.41");
    }

    // The ingredients created before the costs existed have none in the database
    @Test
    void anIngredientWithoutCostCostsNothing() {
        bread.setUnitCost(null);

        assertThat(ingredientService.unitCostOf(new OrderLine(burger, 1))).isEqualByComparingTo("0");
    }

    @Test
    void consumeTakesTheIngredientsFromTheStockAndChecksTheProducts() {
        ingredientService.consume(List.of(new OrderLine(burger, 4)));

        assertThat(bread.getStock()).isEqualTo(6);
        assertThat(beef.getStock()).isEqualTo(6);
        assertThat(lettuce.getStock()).isEqualTo(20);
        verify(productRepository).findActiveWithoutStock();
        verify(comboRepository).findActiveWithInactiveDefault();
    }

    @Test
    void consumeTakesNothingWhenSomeIngredientHasNotEnoughStock() {
        List<OrderLine> lines = List.of(new OrderLine(burger, 6));

        assertThatThrownBy(() -> ingredientService.consume(lines))
                .isInstanceOf(OutOfStockException.class)
                .hasMessage("Not enough stock for the order: Lechuga");
        assertThat(bread.getStock()).isEqualTo(10);
        assertThat(lettuce.getStock()).isEqualTo(100);
    }

    @Test
    void theProductsWithoutStockLeaveTheMenuAndComeBackWithStock() {
        Product drink = withId(new Product("Cola", new BigDecimal("2.20"), null, "Drinks"), 3);
        Combo combo = withId(new Combo("Kombo", new BigDecimal("10.50"), null, "Combos"), 20);
        when(productRepository.findActiveWithoutStock()).thenReturn(List.of(burger));
        when(comboRepository.findActiveWithInactiveDefault()).thenReturn(List.of(combo));

        ingredientService.refreshAvailability();

        assertThat(burger.isActive()).isFalse();
        assertThat(burger.isOutOfStock()).isTrue();
        assertThat(combo.isActive()).isFalse();
        assertThat(combo.isOutOfStock()).isTrue();

        when(productRepository.findActiveWithoutStock()).thenReturn(List.of());
        when(comboRepository.findActiveWithInactiveDefault()).thenReturn(List.of());
        when(productRepository.findOutOfStockWithStock()).thenReturn(List.of(burger));
        when(comboRepository.findOutOfStockWithActiveDefaults()).thenReturn(List.of(combo));

        ingredientService.refreshAvailability();

        assertThat(burger.isActive()).isTrue();
        assertThat(burger.isOutOfStock()).isFalse();
        assertThat(combo.isActive()).isTrue();
        assertThat(drink.isActive()).isTrue();
    }

    @Test
    void theAdministratorChangesTheStockAndTheProductsAreChecked() {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(bread));

        IngredientDTO updated = ingredientService.updateStock(1L, 2);

        assertThat(updated.stock()).isEqualTo(2);
        assertThat(updated.lowStock()).isTrue();
        verify(productRepository).findOutOfStockWithStock();
    }

    @Test
    void createAndUpdateTrimTheTexts() {
        when(ingredientRepository.save(any(Ingredient.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(bread));

        IngredientDTO created = ingredientService.create(new IngredientRequestDTO(" Cebolla ", " g ", 500, 100,
                new BigDecimal("0.0025")));
        IngredientDTO updated = ingredientService.update(1L, new IngredientRequestDTO("Pan brioche", "unidades",
                1, 5, new BigDecimal("0.30")));

        assertThat(created.name()).isEqualTo("Cebolla");
        assertThat(created.unit()).isEqualTo("g");
        assertThat(created.lowStock()).isFalse();
        assertThat(created.unitCost()).isEqualByComparingTo("0.0025");
        assertThat(updated.unitCost()).isEqualByComparingTo("0.30");
        assertThat(updated.name()).isEqualTo("Pan brioche");
        assertThat(updated.alertLimit()).isEqualTo(5);
        assertThat(updated.lowStock()).isTrue();
    }

    @Test
    void anIngredientUsedByProductsOrExtrasCannotBeDeleted() {
        when(ingredientRepository.findById(1L)).thenReturn(Optional.of(bread));
        when(productRepository.findUsingIngredient(bread)).thenReturn(List.of(burger));
        when(categoryExtraRepository.findCategoriesWithIngredient(bread)).thenReturn(List.of());

        assertThatThrownBy(() -> ingredientService.delete(1L))
                .isInstanceOf(IngredientInUseException.class)
                .satisfies(exception -> assertThat(((IngredientInUseException) exception).getProducts())
                        .containsExactly(new ProductReferenceDTO(1L, "Hamburguesa")));
        verify(ingredientRepository, never()).delete(any());
    }

    @Test
    void anUnusedIngredientIsDeletedAndThePastOrdersForgetIt() {
        when(ingredientRepository.findById(4L)).thenReturn(Optional.of(bacon));
        when(productRepository.findUsingIngredient(bacon)).thenReturn(List.of());
        when(categoryExtraRepository.findCategoriesWithIngredient(bacon)).thenReturn(List.of());

        ingredientService.delete(4L);

        verify(ingredientRepository).detachFromOrders(bacon);
        verify(ingredientRepository).delete(bacon);
    }

    @Test
    void anIngredientThatDoesNotExistIsNotFound() {
        when(ingredientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ingredientService.findById(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void theInventoryOfTheEmployeesIsReadInTheOrderOfTheDatabaseWithTheStatusOfTheStock() {
        bacon.setStock(2);
        Pageable firstPage = PageRequest.of(0, 20);
        when(ingredientRepository.findInventory(false, firstPage))
                .thenReturn(new PageImpl<>(List.of(bacon, bread), firstPage, 2));
        when(ingredientRepository.findInventory(true, PageRequest.of(1, 5)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(1, 5), 1));

        Page<IngredientDTO> inventory = ingredientService.findInventory(false, 0, 20);
        Page<IngredientDTO> lowOnes = ingredientService.findInventory(true, 1, 5);

        // The order comes from the database (the low ones first): the service keeps it
        assertThat(inventory.getContent()).extracting(IngredientDTO::name, IngredientDTO::lowStock)
                .containsExactly(tuple("Bacon", true), tuple("Pan de hamburguesa", false));
        assertThat(lowOnes.getTotalElements()).isEqualTo(1);
        assertThat(lowOnes.getNumber()).isEqualTo(1);
    }

    @Test
    void theStockIsLowOnlyBelowTheAlertLimit() {
        assertThat(new Ingredient("Pan", "unidades", 3, 3).isLowStock()).isFalse();
        assertThat(new Ingredient("Pan", "unidades", 2, 3).isLowStock()).isTrue();
    }
}
