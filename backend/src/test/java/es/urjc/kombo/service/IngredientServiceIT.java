package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.TestcontainersConfiguration;
import es.urjc.kombo.dto.AddedIngredientRequestDTO;
import es.urjc.kombo.dto.CustomizationRequestDTO;
import es.urjc.kombo.dto.IngredientDTO;
import es.urjc.kombo.dto.OrderDTO;
import es.urjc.kombo.dto.OrderLineRequestDTO;
import es.urjc.kombo.dto.OrderRequestDTO;
import es.urjc.kombo.dto.OrderUpdateDTO;
import es.urjc.kombo.model.CategoryExtra;
import es.urjc.kombo.model.ChoiceGroup;
import es.urjc.kombo.model.Combo;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.Order;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.CategoryExtraRepository;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.OrderRepository;
import es.urjc.kombo.repository.ProductRepository;

// Inventory with the real services and a MySQL database (Testcontainers), without sample data. Each test runs in a
// transaction that is rolled back, so the other tests do not see its ingredients and products.
@SpringBootTest(properties = "kombo.sample-data.enabled=false")
@Import(TestcontainersConfiguration.class)
@Transactional
class IngredientServiceIT {

    @Autowired
    private IngredientService ingredientService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private IngredientRepository ingredientRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryExtraRepository categoryExtraRepository;

    @Autowired
    private OrderRepository orderRepository;

    private Ingredient bread;
    private Ingredient lettuce;
    private Ingredient bacon;
    private Product burger;
    private Combo combo;

    @BeforeEach
    void setUp() {
        bread = ingredientRepository.save(new Ingredient("Inventory bread", "unidades", 3, 1));
        lettuce = ingredientRepository.save(new Ingredient("Inventory lettuce", "g", 100, 10));
        bacon = ingredientRepository.save(new Ingredient("Inventory bacon", "lonchas", 20, 5));
        burger = new Product("Inventory burger", new BigDecimal("8.00"), null, "Burgers");
        burger.addIngredient(bread, 1);
        burger.addIngredient(lettuce, 20);
        productRepository.save(burger);
        combo = new Combo("Inventory kombo", new BigDecimal("10.00"), null, "Combos");
        combo.addChoiceGroup(new ChoiceGroup("Hamburguesa", 2, false, List.of(burger), burger));
        productRepository.save(combo);
        categoryExtraRepository.save(new CategoryExtra("Burgers", bacon, 2, new BigDecimal("1.00"), 3));
    }

    // Without lettuce and with an extra of bacon: the lettuce is not used and the bacon is (2 slices per unit).
    // A cancelled order does not give anything back.
    @Test
    void anOrderTakesWhatItUsesWithTheChangesOfTheCustomer() {
        CustomizationRequestDTO changes = new CustomizationRequestDTO(List.of(lettuce.getId()),
                List.of(new AddedIngredientRequestDTO(null, bacon.getId(), 1)));
        OrderDTO order = orderService.create(request(new OrderLineRequestDTO(burger.getId(), 2, null, null,
                changes)), null);

        assertThat(bread.getStock()).isEqualTo(1);
        assertThat(lettuce.getStock()).isEqualTo(100);
        assertThat(bacon.getStock()).isEqualTo(16);

        orderService.update(order.id(), new OrderUpdateDTO(Order.OrderStatus.CANCELLED, null));
        assertThat(bread.getStock()).isEqualTo(1);
    }

    // The kombo uses 2 burgers: after it there is 1 bread, so the kombo leaves the menu (its default burger is
    // still active). After the last burger there is no bread: the burger leaves the menu too. They come back when
    // the administrator adds stock.
    @Test
    void theProductsWithoutStockLeaveTheMenuUntilThereIsStockAgain() {
        orderService.create(request(new OrderLineRequestDTO(combo.getId(), 1)), null);
        assertThat(burger.isActive()).isTrue();

        orderService.create(request(new OrderLineRequestDTO(burger.getId(), 1)), null);
        productRepository.flush();

        assertThat(bread.getStock()).isZero();
        assertThat(productRepository.findById(burger.getId()).orElseThrow().isOutOfStock()).isTrue();
        assertThat(productRepository.findById(combo.getId()).orElseThrow().isActive()).isFalse();
        assertThat(productRepository.findByIdAndActiveTrue(burger.getId())).isEmpty();

        ingredientService.updateStock(bread.getId(), 50);
        productRepository.flush();

        assertThat(burger.isActive()).isTrue();
        assertThat(burger.isOutOfStock()).isFalse();
        assertThat(combo.isActive()).isTrue();
    }

    @Test
    void anOrderWithoutEnoughStockIsRejectedAndTakesNothing() {
        OrderRequestDTO request = request(new OrderLineRequestDTO(burger.getId(), 4));
        long ordersBefore = orderRepository.count();

        assertThatThrownBy(() -> orderService.create(request, null))
                .isInstanceOf(OutOfStockException.class)
                .hasMessageContaining("Inventory bread");
        assertThat(bread.getStock()).isEqualTo(3);
        assertThat(orderRepository.count()).isEqualTo(ordersBefore);
    }

    // A product deactivated by hand is not activated when there is stock again
    @Test
    void aProductDeactivatedByHandStaysDeactivated() {
        burger.setActive(false);
        ingredientService.updateStock(bread.getId(), 0);
        ingredientService.updateStock(bread.getId(), 10);
        productRepository.flush();

        assertThat(burger.isActive()).isFalse();
        assertThat(burger.isOutOfStock()).isFalse();
    }

    @Test
    void anIngredientInUseIsNotDeletedAndAnUnusedOneIsDeletedKeepingThePastOrders() {
        assertThatThrownBy(() -> ingredientService.delete(bread.getId()))
                .isInstanceOf(IngredientInUseException.class)
                .hasMessageContaining("Inventory burger");
        assertThatThrownBy(() -> ingredientService.delete(bacon.getId()))
                .isInstanceOf(IngredientInUseException.class)
                .hasMessageContaining("Burgers");

        // The bacon was added to an order; then it stops being an extra and is deleted
        OrderDTO order = orderService.create(request(new OrderLineRequestDTO(burger.getId(), 1, null, null,
                new CustomizationRequestDTO(List.of(), List.of(new AddedIngredientRequestDTO(null, bacon.getId(),
                        1))))), null);
        categoryExtraRepository.deleteByCategory("Burgers");
        ingredientService.delete(bacon.getId());
        ingredientRepository.flush();

        assertThat(ingredientRepository.findById(bacon.getId())).isEmpty();
        assertThat(orderRepository.findById(order.id()).orElseThrow().getLines()).singleElement()
                .satisfies(line -> assertThat(line.getChanges()).singleElement().satisfies(change -> {
                    assertThat(change.getIngredient()).isNull();
                    assertThat(change.getIngredientName()).isEqualTo("Inventory bacon");
                }));
    }

    // The inventory of the employees, sorted by the database: the ones that ran out first, then the low ones and then
    // the rest, each group by name; the filter leaves only the first two groups. Only the ingredients of this test are
    // checked (the database can have others).
    @Test
    void theInventoryShowsTheIngredientsThatNeedStockFirst() {
        Ingredient onions = ingredientRepository.save(new Ingredient("Inventory onions", "g", 0, 0));
        ingredientService.updateStock(lettuce.getId(), 5);

        assertThat(inventoryOfThisTest(false)).extracting(IngredientDTO::name, IngredientDTO::lowStock).containsExactly(
                tuple("Inventory onions", false), tuple("Inventory lettuce", true), tuple("Inventory bacon", false),
                tuple("Inventory bread", false));
        assertThat(inventoryOfThisTest(true)).extracting(IngredientDTO::name)
                .containsExactly("Inventory onions", "Inventory lettuce");
        assertThat(ingredientService.findInventory(true, 0, 100).getContent())
                .allMatch(ingredient -> ingredient.lowStock() || ingredient.stock() == 0)
                .extracting(IngredientDTO::id).contains(onions.getId());
    }

    private List<IngredientDTO> inventoryOfThisTest(boolean lowOnly) {
        return ingredientService.findInventory(lowOnly, 0, 100).getContent().stream()
                .filter(ingredient -> ingredient.name().startsWith("Inventory")).toList();
    }

    private static OrderRequestDTO request(OrderLineRequestDTO line) {
        return new OrderRequestDTO(List.of(line), Order.DeliveryType.TAKE_AWAY, null, Order.PaymentMethod.CARD,
                "Ana", "ana@example.com", "600123456");
    }
}
