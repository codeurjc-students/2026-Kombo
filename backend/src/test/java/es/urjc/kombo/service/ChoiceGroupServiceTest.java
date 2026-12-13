package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import es.urjc.kombo.dto.OrderLineChoiceRequestDTO;
import es.urjc.kombo.dto.ProductMapper;
import es.urjc.kombo.model.OrderLineChoice;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.ProductRepository;

// Options of the slots of an open kombo and the products chosen by the customer, with the repository mocked
class ChoiceGroupServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final CategoryExtraRepository categoryExtraRepository = mock(CategoryExtraRepository.class);
    private final ChoiceGroupService service = new ChoiceGroupService(productRepository,
            new CustomizationService(categoryExtraRepository, mock(IngredientRepository.class),
                    Mappers.getMapper(ProductMapper.class)));
    private final TestProducts products = new TestProducts();
    private final List<String> warnings = new ArrayList<>();

    @BeforeEach
    void setUp() {
        // The active drinks of this moment, as the database sorts them
        when(productRepository.findByActiveTrueAndCategoryOrderByName("Drinks"))
                .thenReturn(List.of(products.water, products.cola));
    }

    @Test
    void theOptionsOfASlotAreItsActiveProductsSortedByName() {
        assertThat(service.optionsOf(products.burgerSlot)).containsExactly(products.beef, products.chicken);

        products.chicken.setActive(false);

        assertThat(service.optionsOf(products.burgerSlot)).containsExactly(products.beef);
    }

    @Test
    void theOptionsOfASlotWithEveryDrinkAreTheActiveDrinksOfTheDatabase() {
        assertThat(service.optionsOf(products.drinkSlot)).containsExactly(products.water, products.cola);
        assertThat(products.drinkSlot.getOptions()).isEmpty();
    }

    @Test
    void withoutChoicesTheDefaultProductsAreUsed() {
        List<OrderLineChoice> choices = service.resolveChoices(products.openCombo, null, false, warnings);

        assertThat(choices).extracting(OrderLineChoice::getGroupName, OrderLineChoice::getProductName)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Hamburguesa", "Hamburguesa de carne"),
                        org.assertj.core.groups.Tuple.tuple("Bebida", "Cola"));
        assertThat(warnings).isEmpty();
    }

    @Test
    void theCustomerChoosesAnOptionOfEachSlot() {
        List<OrderLineChoice> choices = service.resolveChoices(products.openCombo,
                List.of(choice(10, 2), choice(11, 4)), false, warnings);

        assertThat(choices).extracting(OrderLineChoice::getProduct).containsExactly(products.chicken, products.water);
        assertThat(choices).extracting(OrderLineChoice::getGroupId).containsExactly(10L, 11L);
    }

    @Test
    void aSlotNeedsExactlyItsNumberOfChoices() {
        List<OrderLineChoiceRequestDTO> twoBurgers = List.of(choice(10, 1), choice(10, 2));

        assertThatThrownBy(() -> service.resolveChoices(products.openCombo, twoBurgers, false, warnings))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessageContaining("needs exactly 1 choices");
    }

    @Test
    void aProductThatIsNotAnOptionNowIsRejectedInAnOrder() {
        // Fries are not an option; a deactivated chicken burger is no longer one
        assertThatThrownBy(() -> service.resolveChoices(products.openCombo, List.of(choice(10, 5)), false, warnings))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("choices: product 5 is not an option of slot 'Hamburguesa'");
        products.chicken.setActive(false);
        assertThatThrownBy(() -> service.resolveChoices(products.openCombo, List.of(choice(10, 2)), false, warnings))
                .isInstanceOf(InvalidOrderException.class);
        // A slot that does not belong to the kombo
        assertThatThrownBy(() -> service.resolveChoices(products.openCombo, List.of(choice(99, 1)), false, warnings))
                .isInstanceOf(InvalidOrderException.class);
    }

    @Test
    void whenRepairingAChoiceThatIsNoLongerValidIsReplacedByTheDefaultWithAWarning() {
        products.chicken.setActive(false);

        List<OrderLineChoice> choices = service.resolveChoices(products.openCombo,
                List.of(choice(10, 2), choice(11, 4), choice(99, 1)), true, warnings);

        assertThat(choices).extracting(OrderLineChoice::getProduct).containsExactly(products.beef, products.water);
        assertThat(warnings).hasSize(2)
                .anySatisfy(warning -> assertThat(warning).contains("se ha cambiado por «Hamburguesa de carne»"));
    }

    // A slot with a single option works as a fixed product: its only option is chosen
    @Test
    void aSlotWithASingleOptionGetsThatOption() {
        assertThat(service.resolveChoices(products.fixedCombo, null, false, warnings))
                .extracting(OrderLineChoice::getProductName)
                .containsExactly("Hamburguesa de carne", "Patatas", "Cola");
        assertThatThrownBy(() -> service.resolveChoices(products.fixedCombo, List.of(choice(12, 2)), false,
                warnings)).isInstanceOf(InvalidOrderException.class);
    }

    @Test
    void aProductWithoutSlotsHasNoChoices() {
        assertThat(service.resolveChoices(products.oldCombo, null, false, warnings)).isEmpty();
        assertThatThrownBy(() -> service.resolveChoices(products.oldCombo, List.of(choice(10, 1)), false,
                warnings)).isInstanceOf(InvalidOrderException.class);
        assertThat(service.resolveChoices(products.beef, List.of(choice(10, 1)), true, warnings)).isEmpty();
        assertThat(warnings).hasSize(1);
    }

    private static OrderLineChoiceRequestDTO choice(long groupId, long productId) {
        return new OrderLineChoiceRequestDTO(groupId, productId);
    }
}
