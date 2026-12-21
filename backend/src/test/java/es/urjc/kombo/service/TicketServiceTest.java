package es.urjc.kombo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import es.urjc.kombo.dto.TicketFileDTO;
import es.urjc.kombo.model.Ingredient;
import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.Order;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.OrderLineChoice;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.model.User;
import es.urjc.kombo.repository.OrderRepository;
import es.urjc.kombo.security.KomboUserDetails;

// PDF ticket of an order: its content (read back from the PDF) and who can download it, with the repository mocked
class TicketServiceTest {

    private final TestProducts products = new TestProducts();
    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final TicketService ticketService = new TicketService(orderRepository);

    private User owner;
    private Order order;

    @BeforeEach
    void setUp() {
        owner = user(1L, User.Role.CUSTOMER);
        order = new Order(owner, Order.DeliveryType.DELIVERY, Order.PaymentMethod.CARD);
        ReflectionTestUtils.setField(order, "orderNumber", 1010);
        order.setCustomerName("Lucía");
        order.setDeliveryAddress("Calle Mayor 1");
        order.addLine(new OrderLine(products.beef, 2, null, null, List.of(),
                List.of(IngredientChange.removed(new Ingredient("Lechuga", "g", 100, 10))), BigDecimal.ZERO));
        order.addLine(new OrderLine(products.openCombo, 1, Product.Size.LARGE, new BigDecimal("1.00"),
                List.of(new OrderLineChoice(products.burgerSlot, products.chicken),
                        new OrderLineChoice(products.drinkSlot, products.water))));
        order.setDeliveryCost(new BigDecimal("2.50"));
        order.setPaid(true);
        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
    }

    @Test
    void theTicketHasTheRestaurantTheOrderNumberTheProductsAndThePricePaid() throws IOException {
        TicketFileDTO ticket = ticketService.findTicket(10L, new KomboUserDetails(owner), null);

        assertThat(ticket.fileName()).isEqualTo("ticket-1010.pdf");
        assertThat(new String(ticket.content(), 0, 5)).isEqualTo("%PDF-");
        assertThat(textOf(ticket.content())).contains("Kombo", "Pedido nº 1010", "A domicilio: Calle Mayor 1",
                "Cliente: Lucía", "Hamburguesa de carne", "sin lechuga", "17,00 €",
                "Kombo a tu gusto", "Grande · Hamburguesa: Hamburguesa de pollo · Bebida: Agua", "11,50 €",
                "Subtotal", "28,50 €", "Gastos de envío", "2,50 €", "Total", "31,00 €", "Tarjeta - Pagado");
    }

    @Test
    void employeesAndTheAdministratorDownloadAnyTicket() {
        assertThat(ticketService.findTicket(10L, new KomboUserDetails(user(3L, User.Role.EMPLOYEE)), null))
                .isNotNull();
        assertThat(ticketService.findTicket(10L, new KomboUserDetails(user(4L, User.Role.ADMIN)), null))
                .isNotNull();
    }

    @Test
    void anotherCustomerOrSomeoneWithoutSessionNeedsTheCodeOfTheOrder() {
        KomboUserDetails other = new KomboUserDetails(user(2L, User.Role.CUSTOMER));

        assertThatThrownBy(() -> ticketService.findTicket(10L, other, null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> ticketService.findTicket(10L, null, null))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> ticketService.findTicket(10L, null, "wrong-code"))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(ticketService.findTicket(10L, null, order.getTicketCode()).fileName())
                .isEqualTo("ticket-1010.pdf");
    }

    @Test
    void theTicketOfAnOrderThatDoesNotExistIsNotFound() {
        assertThatThrownBy(() -> ticketService.findTicket(99L, null, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void aFreeHomeDeliverySaysSo() throws IOException {
        order.setDeliveryCost(BigDecimal.ZERO);

        assertThat(textOf(ticketService.findTicket(10L, null, order.getTicketCode()).content()))
                .contains("Gastos de envío", "Gratis", "Total 28,50 €");
    }

    @Test
    void everyOrderHasItsOwnCode() {
        Order another = new Order(null, Order.DeliveryType.EAT_IN, Order.PaymentMethod.CASH);

        assertThat(order.getTicketCode()).hasSize(36).isNotEqualTo(another.getTicketCode());
    }

    @Test
    void thePaymentSaysWhatWasPaidOrGivenBack() {
        Order cash = new Order(null, Order.DeliveryType.TAKE_AWAY, Order.PaymentMethod.CASH);
        cash.addLine(new OrderLine(products.cola, 5));
        assertThat(TicketService.paymentStatus(cash)).isEqualTo("Efectivo - Pendiente de pago");

        cash.setStatus(Order.OrderStatus.CANCELLED);
        assertThat(TicketService.paymentStatus(cash)).isEqualTo("Efectivo - No cobrado");

        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setCancellationFee(new BigDecimal("3.10"));
        assertThat(TicketService.paymentStatus(order).replace('\u00a0', ' '))
                .isEqualTo("Tarjeta - Devuelto 27,90 € (cobrado 3,10 €)");
        order.setCancellationFee(BigDecimal.ZERO);
        assertThat(TicketService.paymentStatus(order)).isEqualTo("Tarjeta - Devuelto");
    }

    @Test
    void theDetailsOfALineHaveTheChangesOfItsProductsAndItsGroups() {
        Ingredient bacon = new Ingredient("Bacon", "lonchas", 10, 1);
        OrderLine line = new OrderLine(products.openCombo, 1, null, null,
                List.of(new OrderLineChoice(products.burgerSlot, products.beef,
                        List.of(IngredientChange.extra(bacon, 2)), BigDecimal.ONE)));

        assertThat(TicketService.detailsOf(line)).isEqualTo("Hamburguesa: Hamburguesa de carne (extra de bacon ×2)");
        assertThat(TicketService.detailsOf(new OrderLine(products.cola, 1))).isEmpty();
    }

    // Text of every page of the PDF, with each group of spaces and line breaks (also the non-breaking spaces of the
    // prices) as a single space
    static String textOf(byte[] pdf) throws IOException {
        PdfReader reader = new PdfReader(pdf);
        PdfTextExtractor extractor = new PdfTextExtractor(reader);
        StringBuilder text = new StringBuilder();
        for (int page = 1; page <= reader.getNumberOfPages(); page++) {
            text.append(extractor.getTextFromPage(page)).append('\n');
        }
        reader.close();
        return text.toString().replaceAll("[\\s\u00a0]+", " ");
    }

    private static User user(long id, User.Role role) {
        User user = new User("Name", "Surname", "user" + id + "@kombo.com", null, "hash", role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
