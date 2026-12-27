package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.hibernate.engine.jdbc.proxy.BlobProxy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.TestcontainersConfiguration;
import es.urjc.kombo.dto.AdminProductDTO;
import es.urjc.kombo.dto.ChoiceGroupDTO;
import es.urjc.kombo.dto.ChoiceGroupRequestDTO;
import es.urjc.kombo.dto.ComboRequestDTO;
import es.urjc.kombo.dto.ExtraDTO;
import es.urjc.kombo.dto.ExtraRequestDTO;
import es.urjc.kombo.dto.ImageFileDTO;
import es.urjc.kombo.dto.IngredientGroupRequestDTO;
import es.urjc.kombo.dto.IngredientQuantityDTO;
import es.urjc.kombo.dto.IngredientReferenceDTO;
import es.urjc.kombo.dto.ProductDTO;
import es.urjc.kombo.dto.ProductDetailDTO;
import es.urjc.kombo.dto.ProductIngredientDTO;
import es.urjc.kombo.dto.ProductReferenceDTO;
import es.urjc.kombo.dto.ProductRequestDTO;
import es.urjc.kombo.model.ChoiceGroup;
import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.Image;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.Order;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.ComboRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.OrderRepository;
import es.urjc.kombo.repository.ProductRepository;

// Without sample data: each test creates the products it needs
@SpringBootTest(properties = "kombo.sample-data.enabled=false")
@Import(TestcontainersConfiguration.class)
class ProductServiceIT {

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ComboRepository comboRepository;

    @Autowired
    private IngredientRepository ingredientRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CustomizationService customizationService;

    @Autowired
    private CategoryExtraRepository categoryExtraRepository;

    private static final byte[] IMAGE_CONTENT = {1, 2, 3, 4};

    private Product burger;
    private Product drink;
    private Ingredient bread;
    private Combo menu;

    @BeforeEach
    void setUp() {
        // Combos first, because they reference other products; the extras reference the ingredients
        categoryExtraRepository.deleteAll();
        comboRepository.deleteAll();
        productRepository.deleteAll();
        ingredientRepository.deleteAll();

        bread = ingredientRepository.save(new Ingredient("Bread", "units", 100, 20));
        Ingredient beef = ingredientRepository.save(new Ingredient("Beef", "g", 5000, 1000));

        burger = new Product("Test Burger", new BigDecimal("5.00"), "Test description", "Burgers");
        burger.addIngredient(bread, 1);
        burger.addIngredient(beef, 150);
        burger.setImage(new Image(BlobProxy.generateProxy(IMAGE_CONTENT), "image/png", "Test Burger"));
        drink = new Product("Test Drink", new BigDecimal("1.50"), "Test description", "Drinks");
        Product hidden = new Product("Hidden Burger", new BigDecimal("6.00"), "Not shown in the menu", "Burgers");
        hidden.setActive(false);
        productRepository.saveAll(List.of(burger, drink, hidden));

        menu = new Combo("Test Menu", new BigDecimal("9.00"), "Two burgers", "Combos");
        menu.addChoiceGroup(new ChoiceGroup("Hamburguesas", 2, false, List.of(burger), burger));
        productRepository.save(menu);
    }

    @Test
    void findActiveReturnsOnlyActiveProductsStoredInDatabase() {
        Page<ProductDTO> result = productService.findActive(null, null, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(ProductDTO::name)
                .containsExactlyInAnyOrder("Test Burger", "Test Drink", "Test Menu");
    }

    @Test
    void findActiveFiltersByCategory() {
        Page<ProductDTO> result = productService.findActive("burgers", null, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(ProductDTO::name).containsExactly("Test Burger");
    }

    // The search finds the active products whose name contains the text, without taking into account upper case
    @Test
    void findActiveSearchesByName() {
        Page<ProductDTO> result = productService.findActive(null, "BURGER", PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(ProductDTO::name).containsExactly("Test Burger");
    }

    // Recommendations of the cart. The orders are deleted at the end (@Transactional), because the other tests delete
    // the products.

    @Test
    @Transactional
    void findRecommendedSortsTheProductsByTheirSalesAtThisHour() {
        LocalDateTime yesterday = LocalDateTime.now().minusDays(1);
        LocalDateTime anotherHour = yesterday.minusHours(5);
        sell(drink, 3, yesterday, true, Order.OrderStatus.DELIVERED);
        sell(menu, 1, yesterday, true, Order.OrderStatus.DELIVERED);
        sell(menu, 1, yesterday.minusDays(7), true, Order.OrderStatus.READY);
        // Not sold at this hour: another hour, not paid, cancelled and more than 30 days ago
        sell(burger, 9, anotherHour, true, Order.OrderStatus.DELIVERED);
        sell(burger, 9, yesterday, false, Order.OrderStatus.IN_PREPARATION);
        sell(burger, 9, yesterday, true, Order.OrderStatus.CANCELLED);
        sell(burger, 9, yesterday.minusDays(30), true, Order.OrderStatus.DELIVERED);

        assertThat(recommended(List.of())).containsExactly("Test Drink", "Test Menu", "Test Burger");
        // With the best-selling ones in the cart, the next ones are recommended
        assertThat(recommended(List.of(drink.getId()))).containsExactly("Test Menu", "Test Burger");
        assertThat(recommended(List.of(drink.getId(), menu.getId()))).containsExactly("Test Burger");
        assertThat(recommended(List.of(drink.getId(), menu.getId(), burger.getId()))).isEmpty();
    }

    // At an hour without sales, the best-selling products of the whole day come first and then the rest by name
    @Test
    @Transactional
    void findRecommendedUsesTheSalesOfTheDayWhenThereAreNoneAtThisHour() {
        assertThat(recommended(List.of())).containsExactly("Test Burger", "Test Drink", "Test Menu");

        sell(menu, 2, LocalDateTime.now().minusDays(1).minusHours(5), true, Order.OrderStatus.DELIVERED);

        assertThat(recommended(List.of())).containsExactly("Test Menu", "Test Burger", "Test Drink");
        // The active products only: a product that sells is not recommended once it leaves the menu
        menu.setActive(false);
        assertThat(recommended(List.of())).containsExactly("Test Burger", "Test Drink");
    }

    private List<String> recommended(List<Long> excludedIds) {
        return productService.findRecommended(excludedIds, PageRequest.of(0, 10)).map(ProductDTO::name).getContent();
    }

    private void sell(Product product, int units, LocalDateTime createdAt, boolean paid, Order.OrderStatus status) {
        Order order = new Order(null, Order.DeliveryType.EAT_IN, Order.PaymentMethod.CASH);
        order.addLine(product, units);
        order.setCreatedAt(createdAt);
        order.setPaid(paid);
        order.setStatus(status);
        orderRepository.save(order);
    }

    @Test
    void findActiveCombinesTheCategoryAndTheSearch() {
        assertThat(productService.findActive("Drinks", "test", PageRequest.of(0, 10)).getContent())
                .extracting(ProductDTO::name).containsExactly("Test Drink");
        assertThat(productService.findActive("Drinks", "burger", PageRequest.of(0, 10)).getContent()).isEmpty();
    }

    // Combos are products too: they are listed in their own category
    @Test
    void findActiveListsTheCombosInTheirCategory() {
        Page<ProductDTO> result = productService.findActive("Combos", null, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(ProductDTO::name).containsExactly("Test Menu");
    }

    @Test
    void findActiveReturnsTheRequestedPage() {
        Page<ProductDTO> result = productService.findActive(null, null, PageRequest.of(1, 2));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
    }

    @Test
    void findByIdReturnsTheIngredientsOfAProduct() {
        ProductDetailDTO detail = productService.findById(burger.getId());

        assertThat(detail.combo()).isFalse();
        assertThat(detail.choiceGroups()).isEmpty();
        assertThat(detail.ingredients())
                .extracting(ProductIngredientDTO::name, ProductIngredientDTO::quantity)
                .containsExactly(tuple("Beef", 150),
                        tuple("Bread", 1));
    }

    @Test
    void findByIdReturnsTheSlotsAndIngredientsOfACombo() {
        ProductDetailDTO detail = productService.findById(menu.getId());

        assertThat(detail.combo()).isTrue();
        assertThat(detail.choiceGroups()).extracting(ChoiceGroupDTO::name, ChoiceGroupDTO::numberOfChoices)
                .containsExactly(tuple("Hamburguesas", 2));
        assertThat(detail.choiceGroups().get(0).options()).extracting(ProductDTO::name).containsExactly("Test Burger");
        assertThat(detail.ingredients())
                .extracting(ProductIngredientDTO::name, ProductIngredientDTO::quantity)
                .containsExactly(tuple("Beef", 300),
                        tuple("Bread", 2));
    }

    @Test
    void findImageReturnsTheContentAndTypeOfTheProductImage() throws IOException {
        ImageFileDTO image = productService.findImage(burger.getId());

        assertThat(image.contentType()).isEqualTo("image/png");
        assertThat(image.content().getContentAsByteArray()).containsExactly(IMAGE_CONTENT);
    }

    @Test
    void findImageThrowsWhenTheProductHasNoImage() {
        long menuId = menu.getId();

        assertThatThrownBy(() -> productService.findImage(menuId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product " + menuId + " has no image");
    }

    // Management of the administrator

    @Test
    void createAndUpdateProductStoreItsIngredientsInTheDatabase() {
        AdminProductDTO created = productService.createProduct(new ProductRequestDTO("New Burger",
                new BigDecimal("6.25"), "New", "Burgers", List.of(new IngredientQuantityDTO(bread.getId(), 2))));

        assertThat(productService.findForManagement(created.id()).ingredients())
                .extracting(ProductIngredientDTO::name, ProductIngredientDTO::quantity)
                .containsExactly(tuple("Bread", 2));

        productService.updateProduct(created.id(), new ProductRequestDTO("New Burger XL", new BigDecimal("7.00"),
                null, "Burgers", List.of()));

        Product stored = productRepository.findById(created.id()).orElseThrow();
        assertThat(stored.getName()).isEqualTo("New Burger XL");
        assertThat(stored.getPrice()).isEqualByComparingTo("7.00");
        assertThat(productService.findForManagement(created.id()).ingredients()).isEmpty();
    }

    @Test
    void createComboStoresItsSlotsAndUpdateComboReplacesThem() {
        AdminProductDTO combo = productService.createCombo(new ComboRequestDTO("New Menu", new BigDecimal("6.00"),
                null, List.of(slot("Hamburguesa", 1, burger), slot("Bebida", 1, drink))));

        assertThat(productService.findById(combo.id()).choiceGroups()).extracting(ChoiceGroupDTO::name)
                .containsExactly("Hamburguesa", "Bebida");
        assertThat(productRepository.findById(combo.id()).orElseThrow().getCategory()).isEqualTo("Combos");

        productService.updateCombo(combo.id(), new ComboRequestDTO("New Menu", new BigDecimal("4.00"), null,
                List.of(slot("Bebidas", 2, drink))));

        assertThat(productService.findById(combo.id()).choiceGroups())
                .extracting(ChoiceGroupDTO::name, ChoiceGroupDTO::numberOfChoices)
                .containsExactly(tuple("Bebidas", 2));
    }

    // A slot with a single option (the default)
    private static ChoiceGroupRequestDTO slot(String name, int choices, Product option) {
        return new ChoiceGroupRequestDTO(name, choices, false, List.of(option.getId()), option.getId());
    }

    @Test
    void aProductCanOnlyBeDeactivatedWhenNoActiveKomboIncludesIt() {
        assertThatThrownBy(() -> productService.changeActive(burger.getId(), false))
                .isInstanceOf(ProductInUseException.class)
                .hasMessage("The product is in active combos: Test Menu");

        productService.changeActive(menu.getId(), false);
        productService.changeActive(burger.getId(), false);

        assertThat(productRepository.findById(burger.getId()).orElseThrow().isActive()).isFalse();
        assertThat(productService.findActive(null, null, PageRequest.of(0, 10)).getContent())
                .extracting(ProductDTO::name)
                .containsExactly("Test Drink");
        // The kombo cannot be activated again while it includes the deactivated burger
        assertThatThrownBy(() -> productService.changeActive(menu.getId(), true))
                .isInstanceOf(ProductInUseException.class)
                .hasMessage("The combo includes deactivated products: Test Burger");
    }

    @Test
    void aProductRemovedFromItsKomboWithANewPriceCanBeDeactivated() {
        // The kombo keeps 2 units of the drink, with the price written by the administrator
        productService.updateCombo(menu.getId(), new ComboRequestDTO("Test Menu", new BigDecimal("3.50"), "Drinks",
                List.of(slot("Bebidas", 2, drink))));

        productService.changeActive(burger.getId(), false);

        // Read again from the database (the products of the kombo are loaded lazily)
        AdminProductDTO stored = productService.findForManagement(menu.getId());
        assertThat(stored.price()).isEqualByComparingTo("3.50");
        assertThat(stored.choiceGroups()).singleElement()
                .satisfies(group -> assertThat(group.defaultProduct().id()).isEqualTo(drink.getId()));
        assertThat(productRepository.findById(burger.getId()).orElseThrow().isActive()).isFalse();
    }

    @Test
    void theManagementListsActiveAndInactiveProductsAndKombos() {
        PageRequest page = PageRequest.of(0, 10, Sort.by("name"));

        assertThat(productService.findForManagement(null, null, page).getContent()).extracting(AdminProductDTO::name)
                .containsExactly("Hidden Burger", "Test Burger", "Test Drink", "Test Menu");
        assertThat(productService.findForManagement(true, false, page).getContent()).extracting(AdminProductDTO::name)
                .containsExactly("Test Burger", "Test Drink");
        assertThat(productService.findForManagement(false, null, page).getContent()).extracting(AdminProductDTO::name)
                .containsExactly("Hidden Burger");
        assertThat(productService.findForManagement(null, true, page).getContent()).extracting(AdminProductDTO::name)
                .containsExactly("Test Menu");
    }

    // Kombos: the options of a slot at each moment and the deactivation of the products of the slots

    @Test
    void aSlotWithEveryDrinkOffersTheActiveDrinksOfEachMoment() {
        Product water = productRepository.save(new Product("Test Water", new BigDecimal("1.20"), null, "Drinks"));
        Combo open = new Combo("Open Menu", new BigDecimal("8.00"), null, "Combos");
        open.addChoiceGroup(new ChoiceGroup("Bebida", 1, true, List.of(), drink));
        productRepository.save(open);
        // A drink created after the kombo is also an option
        productRepository.save(new Product("Test Juice", new BigDecimal("2.00"), null, "Drinks"));

        assertThat(drinkOptions(open)).containsExactly("Test Drink", "Test Juice", "Test Water");

        // A drink that is only an option because of "Todas las bebidas" can be deactivated and is no longer offered
        productService.changeActive(water.getId(), false);
        assertThat(drinkOptions(open)).containsExactly("Test Drink", "Test Juice");
        // The default drink cannot be deactivated
        long drinkId = drink.getId();
        assertThatThrownBy(() -> productService.changeActive(drinkId, false))
                .isInstanceOf(ProductInUseException.class)
                .hasMessage("The product is in active combos: Open Menu");
    }

    @Test
    void anOptionChosenByTheAdministratorCannotBeDeactivatedWhileTheKomboIsActive() {
        Product chicken = productRepository.save(new Product("Test Chicken", new BigDecimal("5.50"), null, "Burgers"));
        Combo open = new Combo("Open Menu", new BigDecimal("8.00"), null, "Combos");
        open.addChoiceGroup(new ChoiceGroup("Hamburguesa", 1, false, List.of(burger, chicken), burger));
        productRepository.save(open);
        long chickenId = chicken.getId();

        assertThatThrownBy(() -> productService.changeActive(chickenId, false))
                .isInstanceOf(ProductInUseException.class)
                .extracting(exception -> ((ProductInUseException) exception).getProducts())
                .satisfies(combos -> assertThat(combos).extracting(ProductReferenceDTO::name)
                        .containsExactly("Open Menu"));

        // Once the kombo is deactivated, the option can be deactivated too
        productService.changeActive(open.getId(), false);
        assertThat(productService.changeActive(chickenId, false).active()).isFalse();

        // The kombo can be activated again: the slot keeps the burger, its default, and the chicken is not offered
        assertThat(productService.changeActive(open.getId(), true).active()).isTrue();
        assertThat(productService.findById(open.getId()).choiceGroups().get(0).options())
                .extracting(ProductDTO::name).containsExactly("Test Burger");
    }

    // Customization: the groups of ingredients of a product and the extras of its category in a real database

    @Test
    void aProductKeepsItsGroupsOfIngredientsAndTheirChangesReplaceThem() {
        Ingredient chocolate = ingredientRepository.save(new Ingredient("Sirope de chocolate", "ml", 100, 10));
        Ingredient caramel = ingredientRepository.save(new Ingredient("Sirope de caramelo", "ml", 100, 10));
        AdminProductDTO created = productService.createProduct(new ProductRequestDTO("Helado", new BigDecimal("3.50"),
                null, "Desserts", List.of(), List.of(new IngredientGroupRequestDTO("Sirope", 1, 3,
                        new BigDecimal("0.50"), 30, List.of(chocolate.getId(), caramel.getId()), chocolate.getId()))));

        ProductDetailDTO detail = productService.findById(created.id());
        assertThat(detail.customizable()).isTrue();
        assertThat(detail.ingredientGroups()).singleElement().satisfies(group -> {
            assertThat(group.options()).extracting(IngredientReferenceDTO::name)
                    .containsExactly("Sirope de caramelo", "Sirope de chocolate");
            assertThat(group.defaultIngredient().name()).isEqualTo("Sirope de chocolate");
        });

        // Changed without groups: the old group is deleted
        productService.updateProduct(created.id(), new ProductRequestDTO("Helado", new BigDecimal("3.50"), null,
                "Desserts", List.of()));
        assertThat(productService.findById(created.id()).ingredientGroups()).isEmpty();
    }

    @Test
    void theExtrasOfACategoryAreOfferedInItsProducts() {
        Ingredient bacon = ingredientRepository.save(new Ingredient("Bacon", "lonchas", 100, 10));

        customizationService.replaceExtras("Burgers",
                List.of(new ExtraRequestDTO(bacon.getId(), 1, new BigDecimal("1.00"), 2)));

        ProductDetailDTO detail = productService.findById(burger.getId());
        assertThat(detail.ingredientsRemovable()).isTrue();
        assertThat(detail.extras()).extracting(ExtraDTO::name, ExtraDTO::maxUnits).containsExactly(tuple("Bacon", 2));
        // The drinks are not customized: no extras
        assertThat(productService.findById(drink.getId()).extras()).isEmpty();
        customizationService.replaceExtras("Burgers", List.of());
        assertThat(productService.findById(burger.getId()).extras()).isEmpty();
    }

    private List<String> drinkOptions(Combo combo) {
        return productService.findById(combo.getId()).choiceGroups().get(0).options().stream()
                .map(ProductDTO::name).toList();
    }
}
