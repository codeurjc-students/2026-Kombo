package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import es.urjc.kombo.dto.AddedIngredientRequestDTO;
import es.urjc.kombo.dto.CustomizationRequestDTO;
import es.urjc.kombo.dto.OrderLineChoiceDTO;
import es.urjc.kombo.dto.OrderLineChoiceRequestDTO;
import es.urjc.kombo.dto.OrderLineDTO;
import es.urjc.kombo.dto.OrderLineMapper;
import es.urjc.kombo.dto.OrderLineRequestDTO;
import es.urjc.kombo.dto.ProductMapper;
import es.urjc.kombo.dto.QuoteDTO;
import es.urjc.kombo.dto.QuoteRequestDTO;
import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.model.Settings;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.ProductRepository;

// Prices of the lines (base price + size supplement), sizes, identity of the lines of the cart and quotes, with the
// repository mocked and the default supplements (medium 0.50, large 1.00)
class PricingServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final SettingsService settingsService = mock(SettingsService.class);
    private final CategoryExtraRepository categoryExtraRepository = mock(CategoryExtraRepository.class);
    private final TestProducts products = new TestProducts();
    private final Settings settings = new Settings();
    private final List<String> warnings = new ArrayList<>();
    private PricingService pricingService;

    @BeforeEach
    void setUp() {
        ProductMapper productMapper = Mappers.getMapper(ProductMapper.class);
        OrderLineMapper orderLineMapper = Mappers.getMapper(OrderLineMapper.class);
        // The generated mapper receives the product mapper by injection in the application
        ReflectionTestUtils.setField(orderLineMapper, "productMapper", productMapper);
        CustomizationService customizationService = new CustomizationService(categoryExtraRepository,
                mock(IngredientRepository.class), productMapper);
        pricingService = new PricingService(productRepository,
                new ChoiceGroupService(productRepository, customizationService), settingsService, orderLineMapper,
                customizationService);
        when(settingsService.findSettings()).thenReturn(settings);
        for (Product product : List.of(products.beef, products.chicken, products.cola, products.water, products.fries,
                products.openCombo, products.fixedCombo)) {
            when(productRepository.findByIdAndActiveTrue(product.getId())).thenReturn(Optional.of(product));
        }
        when(productRepository.findByActiveTrueAndCategoryOrderByName("Drinks"))
                .thenReturn(List.of(products.water, products.cola));
    }

    @Test
    void aProductWithSizesWithoutASizeIsSmallAndPaysNoSupplement() {
        OrderLine line = price(new OrderLineRequestDTO(3L, 2));

        assertThat(line.getSize()).isEqualTo(Product.Size.SMALL);
        assertThat(line.getSizeSupplement()).isEqualByComparingTo("0");
        assertThat(line.getUnitPrice()).isEqualByComparingTo("2.20");
        assertThat(line.getSubtotal()).isEqualByComparingTo("4.40");
    }

    @Test
    void theSupplementOfTheSizeIsAddedToTheBasePrice() {
        settings.setLargeSupplement(new BigDecimal("1.20"));

        assertThat(price(new OrderLineRequestDTO(3L, 1, Product.Size.MEDIUM, null)).getUnitPrice())
                .isEqualByComparingTo("2.70");
        assertThat(price(new OrderLineRequestDTO(3L, 1, Product.Size.LARGE, null)).getUnitPrice())
                .isEqualByComparingTo("3.40");
    }

    @Test
    void aKomboPaysTheSupplementOnceAndNotForEachOfItsProducts() {
        // The fixed kombo has a burger, fries and a cola (two of them with sizes): only one supplement of 1.00
        OrderLine line = price(new OrderLineRequestDTO(21L, 2, Product.Size.LARGE, null));

        assertThat(line.getSizeSupplement()).isEqualByComparingTo("1.00");
        assertThat(line.getUnitPrice()).isEqualByComparingTo("12.50");
        assertThat(line.getSubtotal()).isEqualByComparingTo("25.00");
    }

    @Test
    void aProductWithoutSizesCannotHaveASize() {
        assertThat(price(new OrderLineRequestDTO(1L, 1)).getSize()).isNull();
        assertThat(price(new OrderLineRequestDTO(1L, 1)).getUnitPrice()).isEqualByComparingTo("8.50");
        OrderLineRequestDTO withSize = new OrderLineRequestDTO(1L, 1, Product.Size.LARGE, null);

        assertThatThrownBy(() -> price(withSize))
                .isInstanceOf(InvalidOrderException.class)
                .hasMessage("size: product 1 has no sizes");
        assertThat(pricingService.priceLine(withSize, settings, true, warnings).getSize()).isNull();
    }

    @Test
    void anOpenKomboWithoutChoicesGetsTheDefaultProducts() {
        OrderLine line = price(new OrderLineRequestDTO(20L, 1, Product.Size.MEDIUM, null));

        assertThat(line.getChoices()).extracting(choice -> choice.getProduct().getName())
                .containsExactly("Hamburguesa de carne", "Cola");
        assertThat(line.getUnitPrice()).isEqualByComparingTo("11.00");
    }

    @Test
    void theKeyOfALineIsTheProductTheSizeAndTheChoicesSorted() {
        OrderLine chickenAndWater = price(new OrderLineRequestDTO(20L, 1, null, List.of(choice(11, 4), choice(10, 2))));
        OrderLine sameInOtherOrder = price(new OrderLineRequestDTO(20L, 3, null, List.of(choice(10, 2), choice(11, 4))));
        OrderLine defaults = price(new OrderLineRequestDTO(20L, 1));
        OrderLine large = price(new OrderLineRequestDTO(20L, 1, Product.Size.LARGE, List.of(choice(10, 2),
                choice(11, 4))));

        assertThat(chickenAndWater.getKey()).isEqualTo("20|SMALL|10:2,11:4")
                .isEqualTo(sameInOtherOrder.getKey())
                .isNotEqualTo(defaults.getKey())
                .isNotEqualTo(large.getKey());
        assertThat(price(new OrderLineRequestDTO(1L, 1)).getKey()).isEqualTo("1||");
    }

    // The changes of the customer add their supplement to the unit price and make a different line in the cart,
    // also in the products of a kombo
    @Test
    void theChangesOfTheCustomerAreAddedToThePriceAndToTheKey() {
        Ingredient bacon = TestProducts.withId(new Ingredient("Bacon", "lonchas", 10, 2), 30);
        when(categoryExtraRepository.findByCategoryOrderByIngredientName("Burgers"))
                .thenReturn(List.of(new CategoryExtra("Burgers", bacon, 1, new BigDecimal("1.00"), 2)));
        CustomizationRequestDTO twoBacon = new CustomizationRequestDTO(null,
                List.of(new AddedIngredientRequestDTO(null, 30L, 2)));

        OrderLine burger = price(new OrderLineRequestDTO(1L, 1, null, null, twoBacon));
        assertThat(burger.getUnitPrice()).isEqualByComparingTo("10.50");
        assertThat(burger.getCustomizationSupplement()).isEqualByComparingTo("2.00");
        assertThat(burger.getKey()).isEqualTo("1||[+30x2]")
                .isNotEqualTo(price(new OrderLineRequestDTO(1L, 1)).getKey());

        // The beef of an open kombo with one bacon: 10,50 € + 1,00 €
        OrderLine kombo = price(new OrderLineRequestDTO(20L, 1, null, List.of(new OrderLineChoiceRequestDTO(10L, 1L,
                new CustomizationRequestDTO(null, List.of(new AddedIngredientRequestDTO(null, 30L, 1)))))));
        assertThat(kombo.getUnitPrice()).isEqualByComparingTo("11.50");
        assertThat(kombo.getChoices().get(0).getChanges()).extracting(IngredientChange::getIngredientName)
                .containsExactly("Bacon");
        assertThat(kombo.getKey()).isEqualTo("20|SMALL|10:1[+30x1],11:3");
    }

    @Test
    void aQuoteLeavesOutTheProductsThatAreNotOnTheMenuAndRepairsTheChoices() {
        Product oldBurger = TestProducts.withId(new Product("Hamburguesa antigua", BigDecimal.TEN, null, "Burgers"), 30);
        oldBurger.setActive(false);
        when(productRepository.findByIdAndActiveTrue(30L)).thenReturn(Optional.empty());
        when(productRepository.findById(30L)).thenReturn(Optional.of(oldBurger));
        products.chicken.setActive(false);

        QuoteDTO quote = pricingService.quote(new QuoteRequestDTO(List.of(
                new OrderLineRequestDTO(30L, 1),
                new OrderLineRequestDTO(20L, 2, Product.Size.LARGE, List.of(choice(10, 2), choice(11, 4))))));

        assertThat(quote.lines()).singleElement().satisfies(line -> {
            assertThat(line.key()).isEqualTo("20|LARGE|10:1,11:4");
            assertThat(line.unitPrice()).isEqualByComparingTo("11.50");
            assertThat(line.choices()).extracting(OrderLineChoiceDTO::productName)
                    .containsExactly("Hamburguesa de carne", "Agua");
            assertThat(line.product().customizable()).isTrue();
        });
        assertThat(quote.subtotal()).isEqualByComparingTo("23.00");
        assertThat(quote.warnings()).containsExactly("«Hamburguesa antigua» ya no está en la carta: no se ha añadido.",
                "Una elección de «Hamburguesa» en «Kombo a tu gusto» ya no está disponible: se ha cambiado por "
                        + "«Hamburguesa de carne».");
        assertThat(quote.lines()).extracting(OrderLineDTO::quantity).containsExactly(2);
    }

    private OrderLine price(OrderLineRequestDTO request) {
        return pricingService.priceLine(request, settings, false, warnings);
    }

    private static OrderLineChoiceRequestDTO choice(long groupId, long productId) {
        return new OrderLineChoiceRequestDTO(groupId, productId);
    }
}
