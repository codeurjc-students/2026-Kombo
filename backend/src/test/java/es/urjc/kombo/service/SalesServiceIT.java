package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.TestcontainersConfiguration;
import es.urjc.kombo.dto.OrderDTO;
import es.urjc.kombo.dto.OrderLineRequestDTO;
import es.urjc.kombo.dto.OrderRequestDTO;
import es.urjc.kombo.dto.ProductSalesPointDTO;
import es.urjc.kombo.dto.SalesPointDTO;
import es.urjc.kombo.dto.SalesReportDTO;
import es.urjc.kombo.dto.SalesReportDTO.GroupBy;
import es.urjc.kombo.dto.TopProductDTO;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.Order;
import es.urjc.kombo.model.Order.OrderStatus;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.IngredientRepository;
import es.urjc.kombo.repository.OrderRepository;
import es.urjc.kombo.repository.ProductRepository;

// Real queries on MySQL (Testcontainers), without sample data. The orders are of a week of 2020, so the orders of
// other tests are never in the reports.
@SpringBootTest(properties = "kombo.sample-data.enabled=false")
@Import(TestcontainersConfiguration.class)
@Transactional
class SalesServiceIT {

    private static final LocalDate MONDAY = LocalDate.of(2020, 6, 1);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final LocalDate SUNDAY = MONDAY.plusDays(6);

    @Autowired
    private SalesService salesService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private IngredientRepository ingredientRepository;

    private Product burger;
    private Product cola;

    @BeforeEach
    void setUp() {
        Ingredient beef = ingredientRepository.save(
                new Ingredient("Sales beef", "g", 10000, 10, new BigDecimal("0.0125")));
        burger = new Product("Sales burger", new BigDecimal("9.00"), "Test", "Burgers");
        burger.addIngredient(beef, 150);
        productRepository.save(burger);
        cola = productRepository.save(new Product("Sales cola", new BigDecimal("2.00"), "Test", "Drinks"));

        // Monday: 11.00 and 9.00 at 14 h and 4.00 at 21 h; Tuesday: 2.00 at 14 h
        sell(MONDAY.atTime(14, 5), OrderStatus.DELIVERED, true, line(burger, 1, "1.8750"), line(cola, 1, "0.5000"));
        sell(MONDAY.atTime(14, 59), OrderStatus.READY, true, line(burger, 1, "1.8750"));
        sell(MONDAY.atTime(21, 0), OrderStatus.DELIVERED, true, line(cola, 2, "0.5000"));
        sell(TUESDAY.atTime(14, 0), OrderStatus.DELIVERED, true, line(cola, 1, null));
        // Not counted: cancelled, not paid, and the days before and after the week
        sell(MONDAY.atTime(14, 30), OrderStatus.CANCELLED, true, line(burger, 9, "1.8750"));
        sell(MONDAY.atTime(14, 30), OrderStatus.IN_PREPARATION, false, line(burger, 9, "1.8750"));
        sell(MONDAY.atStartOfDay().minusSeconds(1), OrderStatus.DELIVERED, true, line(burger, 9, "1.8750"));
        sell(SUNDAY.plusDays(1).atStartOfDay(), OrderStatus.DELIVERED, true, line(burger, 9, "1.8750"));
        orderRepository.flush();
    }

    @Test
    void addsUpThePaidOrdersOfEachDay() {
        SalesReportDTO report = salesService.getReport(MONDAY, SUNDAY, GroupBy.DAY);

        assertThat(report.sales()).extracting(SalesPointDTO::date).containsExactly(MONDAY, TUESDAY);
        assertThat(report.sales()).extracting(SalesPointDTO::orders).containsExactly(3L, 1L);
        assertThat(report.sales().get(0).income()).isEqualByComparingTo("24.00");
        assertThat(report.sales().get(1).income()).isEqualByComparingTo("2.00");
        // Cost: 2 burgers and 3 colas (the last cola has no cost, as the orders placed before the costs)
        assertThat(report.summary().orders()).isEqualTo(4);
        assertThat(report.summary().income()).isEqualByComparingTo("26.00");
        assertThat(report.summary().expenses()).isEqualByComparingTo("5.25");
        assertThat(report.summary().profit()).isEqualByComparingTo("20.75");
    }

    @Test
    void addsUpThePaidOrdersOfEachHour() {
        SalesReportDTO report = salesService.getReport(MONDAY, MONDAY, GroupBy.HOUR);

        assertThat(report.sales()).extracting(SalesPointDTO::hour).containsExactly(14, 21);
        assertThat(report.sales()).extracting(SalesPointDTO::orders).containsExactly(2L, 1L);
        assertThat(report.sales().get(0).income()).isEqualByComparingTo("20.00");
    }

    @Test
    void sortsTheBestSellingProductsWithTheirUnits() {
        SalesReportDTO byDay = salesService.getReport(MONDAY, SUNDAY, GroupBy.DAY);
        SalesReportDTO byHour = salesService.getReport(MONDAY, SUNDAY, GroupBy.HOUR);

        assertThat(byDay.topProducts()).containsExactly(new TopProductDTO(cola.getId(), "Sales cola", 4),
                new TopProductDTO(burger.getId(), "Sales burger", 2));
        assertThat(byDay.productSales()).containsExactlyInAnyOrder(
                new ProductSalesPointDTO(burger.getId(), MONDAY, 2),
                new ProductSalesPointDTO(cola.getId(), MONDAY, 3),
                new ProductSalesPointDTO(cola.getId(), TUESDAY, 1));
        assertThat(byHour.productSales()).containsExactlyInAnyOrder(
                new ProductSalesPointDTO(burger.getId(), 14, 2),
                new ProductSalesPointDTO(cola.getId(), 14, 2),
                new ProductSalesPointDTO(cola.getId(), 21, 2));
    }

    @Test
    void aPeriodWithoutSalesIsEmpty() {
        SalesReportDTO report = salesService.getReport(SUNDAY, SUNDAY, GroupBy.HOUR);

        assertThat(report.summary().orders()).isZero();
        assertThat(report.summary().profit()).isEqualByComparingTo("0");
        assertThat(report.sales()).isEmpty();
        assertThat(report.topProducts()).isEmpty();
        assertThat(report.productSales()).isEmpty();
    }

    // The cost of the ingredients is copied into the line: a later change in the inventory does not change it
    @Test
    void anOrderKeepsTheCostOfItsIngredients() {
        OrderDTO placed = orderService.create(new OrderRequestDTO(
                List.of(new OrderLineRequestDTO(burger.getId(), 2)), Order.DeliveryType.TAKE_AWAY, null,
                Order.PaymentMethod.CARD, "Ana", "ana@example.com", null), null);
        burger.getIngredientUsage().keySet().forEach(beef -> beef.setUnitCost(new BigDecimal("9.00")));

        assertThat(orderRepository.findById(placed.id()).orElseThrow().getLines()).singleElement()
                .satisfies(line -> assertThat(line.getUnitCost()).isEqualByComparingTo("1.875"));
    }

    private static OrderLine line(Product product, int quantity, String unitCost) {
        OrderLine line = new OrderLine(product, quantity);
        line.setUnitCost(unitCost == null ? null : new BigDecimal(unitCost));
        return line;
    }

    private void sell(LocalDateTime createdAt, OrderStatus status, boolean paid, OrderLine... lines) {
        Order order = new Order(null, Order.DeliveryType.EAT_IN, Order.PaymentMethod.CASH);
        List.of(lines).forEach(order::addLine);
        order.setCreatedAt(createdAt);
        order.setStatus(status);
        order.setPaid(paid);
        orderRepository.save(order);
    }
}
