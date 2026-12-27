package es.urjc.kombo.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import es.urjc.kombo.dto.TicketFileDTO;
import es.urjc.kombo.model.IngredientChange;
import es.urjc.kombo.model.Order;
import es.urjc.kombo.model.OrderLine;
import es.urjc.kombo.model.OrderLineChoice;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.model.User;
import es.urjc.kombo.repository.OrderRepository;
import es.urjc.kombo.security.KomboUserDetails;

// PDF ticket of an order (complementary technology, made with OpenPDF): the name of the restaurant, the order number,
// the date, the products with their size, choices and changes, the price of each line, the delivery cost, the total
// and the payment. It is a ticket of a till roll (80 mm wide). The texts are in Spanish because the customer reads
// them.
@Service
@Transactional(readOnly = true)
public class TicketService {

    // Width of a till roll ticket (80 mm) and its margins, in points
    private static final float WIDTH = 227;
    private static final float MARGIN = 14;

    private static final Color ORANGE = new Color(0xEA, 0x5D, 0x2F);
    private static final Color GREY = new Color(0x6C, 0x75, 0x7D);
    private static final Font TITLE = new Font(Font.HELVETICA, 20, Font.BOLD, ORANGE);
    private static final Font HEADING = new Font(Font.HELVETICA, 12, Font.BOLD);
    private static final Font NORMAL = new Font(Font.HELVETICA, 8.5f);
    private static final Font BOLD = new Font(Font.HELVETICA, 8.5f, Font.BOLD);
    private static final Font SMALL = new Font(Font.HELVETICA, 7, Font.NORMAL, GREY);

    private static final Locale SPANISH = Locale.of("es", "ES");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Map<Order.DeliveryType, String> DELIVERY_TYPES = Map.of(
            Order.DeliveryType.EAT_IN, "Comer aquí",
            Order.DeliveryType.TAKE_AWAY, "Para llevar",
            Order.DeliveryType.DELIVERY, "A domicilio");
    private static final Map<Order.PaymentMethod, String> PAYMENT_METHODS = Map.of(
            Order.PaymentMethod.CARD, "Tarjeta",
            Order.PaymentMethod.CASH, "Efectivo");
    private static final Map<Product.Size, String> SIZES = Map.of(
            Product.Size.SMALL, "Pequeño",
            Product.Size.MEDIUM, "Mediano",
            Product.Size.LARGE, "Grande");

    private final OrderRepository orderRepository;

    public TicketService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    // The ticket of an order, for the employees and the administrator (any order), the customer who placed it, or
    // anyone with its code (the anonymous customer, who has no session). Without session and without the right code
    // it is a 401 (see GlobalExceptionHandler), and a 403 for a logged in customer.
    public TicketFileDTO findTicket(long id, KomboUserDetails currentUser, String code) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + id + " not found"));
        if (!canRead(order, currentUser, code)) {
            throw new AccessDeniedException("The ticket of order " + id + " belongs to another user");
        }
        return new TicketFileDTO("ticket-" + order.getOrderNumber() + ".pdf", toPdf(order));
    }

    private static boolean canRead(Order order, KomboUserDetails currentUser, String code) {
        if (code != null && code.equals(order.getTicketCode())) {
            return true;
        }
        if (currentUser == null) {
            return false;
        }
        return currentUser.getRole() != User.Role.CUSTOMER
                || order.getUser() != null && order.getUser().getId().equals(currentUser.getId());
    }

    // The PDF of the ticket. Called inside the transaction: the lines of the order are loaded lazily.
    byte[] toPdf(Order order) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(new Rectangle(WIDTH, heightFor(order)), MARGIN, MARGIN, MARGIN, MARGIN);
        PdfWriter.getInstance(document, output);
        document.open();
        document.addTitle("Ticket del pedido nº " + order.getOrderNumber());
        document.addCreator("Kombo");

        document.add(centered("Kombo", TITLE));
        document.add(centered("Pedido nº " + order.getOrderNumber(), HEADING));
        document.add(centered(order.getCreatedAt().format(DATE), NORMAL));
        String delivery = DELIVERY_TYPES.get(order.getDeliveryType());
        if (order.getDeliveryAddress() != null) {
            delivery += ": " + order.getDeliveryAddress();
        }
        document.add(centered(delivery, NORMAL));
        if (order.getCustomerName() != null) {
            document.add(centered("Cliente: " + order.getCustomerName(), NORMAL));
        }
        document.add(separator());
        document.add(linesTable(order));
        document.add(separator());
        document.add(totalsTable(order));
        document.add(separator());
        document.add(centered(paymentStatus(order), BOLD));
        if (order.getStatus() == Order.OrderStatus.CANCELLED) {
            document.add(centered("Pedido cancelado", BOLD));
        }
        document.add(centered("¡Gracias por tu pedido!", SMALL));
        document.close();
        return output.toByteArray();
    }

    // Units, product (with its details below) and price of each line
    private static PdfPTable linesTable(Order order) {
        PdfPTable table = table(new float[] { 2.2f, 10, 4.3f });
        table.addCell(cell("Ud.", BOLD, Element.ALIGN_LEFT));
        table.addCell(cell("Producto", BOLD, Element.ALIGN_LEFT));
        table.addCell(cell("Importe", BOLD, Element.ALIGN_RIGHT));
        for (OrderLine line : order.getLines()) {
            table.addCell(cell(String.valueOf(line.getQuantity()), NORMAL, Element.ALIGN_LEFT));
            Phrase product = new Phrase(line.getProductName(), NORMAL);
            String details = detailsOf(line);
            if (!details.isEmpty()) {
                product.add(new Phrase("\n" + details, SMALL));
            }
            table.addCell(cell(product, Element.ALIGN_LEFT));
            table.addCell(cell(price(line.getSubtotal()), NORMAL, Element.ALIGN_RIGHT));
        }
        return table;
    }

    // Subtotal, delivery cost (home deliveries; "Gratis" from the free delivery threshold, as in the client) and total
    private static PdfPTable totalsTable(Order order) {
        PdfPTable table = table(new float[] { 10, 5 });
        table.addCell(cell("Subtotal", NORMAL, Element.ALIGN_LEFT));
        table.addCell(cell(price(order.getSubtotal()), NORMAL, Element.ALIGN_RIGHT));
        if (order.getDeliveryType() == Order.DeliveryType.DELIVERY) {
            table.addCell(cell("Gastos de envío", NORMAL, Element.ALIGN_LEFT));
            String cost = order.getDeliveryCost().signum() == 0 ? "Gratis" : price(order.getDeliveryCost());
            table.addCell(cell(cost, NORMAL, Element.ALIGN_RIGHT));
        }
        table.addCell(cell("Total", HEADING, Element.ALIGN_LEFT));
        table.addCell(cell(price(order.getTotal()), HEADING, Element.ALIGN_RIGHT));
        return table;
    }

    // Same texts as the client (paymentStatus in utils/delivery.js), for example "Tarjeta - Pagado". A paid order
    // that was cancelled is given back, except the cancellation fee that the restaurant keeps.
    static String paymentStatus(Order order) {
        String method = PAYMENT_METHODS.get(order.getPaymentMethod());
        if (order.getStatus() == Order.OrderStatus.CANCELLED) {
            if (!order.isPaid()) {
                return method + " - No cobrado";
            }
            BigDecimal fee = order.getCancellationFee() == null ? BigDecimal.ZERO : order.getCancellationFee();
            if (fee.signum() > 0) {
                return method + " - Devuelto " + price(order.getTotal().subtract(fee)) + " (cobrado " + price(fee)
                        + ")";
            }
            return method + " - Devuelto";
        }
        return method + " - " + (order.isPaid() ? "Pagado" : "Pendiente de pago");
    }

    // Same texts as the client (lineDetailsText in utils/format.js), for example
    // "Grande · Hamburguesa: Hamburguesa clásica (sin lechuga) · Bebida: Agua" or "sin cebolla, extra de bacon ×2"
    static String detailsOf(OrderLine line) {
        List<String> parts = new ArrayList<>();
        if (line.getSize() != null) {
            parts.add(SIZES.get(line.getSize()));
        }
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (OrderLineChoice choice : line.getChoices()) {
            List<String> changes = changesOf(choice.getChanges());
            String name = changes.isEmpty() ? choice.getProductName()
                    : choice.getProductName() + " (" + String.join("; ", changes) + ")";
            groups.computeIfAbsent(choice.getGroupName(), group -> new ArrayList<>()).add(name);
        }
        groups.forEach((group, names) -> parts.add(group + ": " + String.join(", ", names)));
        parts.addAll(changesOf(line.getChanges()));
        return String.join(" · ", parts);
    }

    // "sin lechuga, extra de bacon ×2" and "Sirope: Sirope de fresa ×2" (one part for the removed and extra
    // ingredients, and one for each group)
    private static List<String> changesOf(List<IngredientChange> changes) {
        List<String> parts = new ArrayList<>();
        String simple = changes.stream()
                .filter(change -> change.getKind() != IngredientChange.Kind.CHOSEN)
                .map(change -> change.getKind() == IngredientChange.Kind.REMOVED
                        ? "sin " + change.getIngredientName().toLowerCase(SPANISH)
                        : "extra de " + change.getIngredientName().toLowerCase(SPANISH) + times(change.getUnits()))
                .collect(Collectors.joining(", "));
        if (!simple.isEmpty()) {
            parts.add(simple);
        }
        Map<String, List<String>> groups = new LinkedHashMap<>();
        changes.stream()
                .filter(change -> change.getKind() == IngredientChange.Kind.CHOSEN)
                .forEach(change -> groups.computeIfAbsent(change.getGroupName(), group -> new ArrayList<>())
                        .add(change.getIngredientName() + times(change.getUnits())));
        groups.forEach((group, names) -> parts.add(group + ": " + String.join(", ", names)));
        return parts;
    }

    private static String times(int units) {
        return units > 1 ? " ×" + units : "";
    }

    static String price(BigDecimal value) {
        return NumberFormat.getCurrencyInstance(SPANISH).format(value);
    }

    // Enough height for the header, the lines (and their details) and the totals; a longer order goes on to a
    // second ticket page
    private static float heightFor(Order order) {
        float lines = 0;
        for (OrderLine line : order.getLines()) {
            // Whole lines of text, of 42 characters each
            int detailLines = detailsOf(line).length() / 42 + 1;
            lines += 14 + 9 * detailLines;
        }
        return 275 + lines;
    }

    private static Paragraph centered(String text, Font font) {
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        paragraph.setSpacingAfter(2);
        return paragraph;
    }

    // A thin grey line across the ticket, as wide as the tables, with some space above and below
    private static PdfPTable separator() {
        PdfPTable line = table(new float[] { 1 });
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(GREY);
        cell.setBorderWidth(0.5f);
        cell.setFixedHeight(4);
        line.addCell(cell);
        line.setSpacingAfter(8);
        return line;
    }

    private static PdfPTable table(float[] widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        return table;
    }

    private static PdfPCell cell(String text, Font font, int alignment) {
        return cell(new Phrase(text, font), alignment);
    }

    private static PdfPCell cell(Phrase phrase, int alignment) {
        PdfPCell cell = new PdfPCell(phrase);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(alignment);
        cell.setPaddingBottom(4);
        return cell;
    }
}
