package es.urjc.kombo.controller;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasLength;
import static org.hamcrest.Matchers.startsWith;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import es.urjc.kombo.TestcontainersConfiguration;
import es.urjc.kombo.repository.OrderRepository;
import es.urjc.kombo.repository.UserRepository;
import es.urjc.kombo.security.JwtService;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

// System tests of the checkout: real server over HTTPS and database with the sample data.
// The whole flow goes through HTTP: read the menu and the delivery cost, place the order and read it back.
// The orders placed here, the addresses they save in the profile of the customer and the users they sign up
// are deleted after each test, because the other system tests share the database and count the sample data
// (for example the order history of the customer in AccessRulesApiIT).
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class OrderApiIT {

    // Every order of these tests uses this email; the sample orders do not
    private static final String TEST_EMAIL = "ana@example.com";
    // Home deliveries of the customer use this address, which is saved in their profile
    private static final String TEST_ADDRESS = "Calle de las Pruebas 1";
    private static final String OTHER_CUSTOMER = "other-customer@example.com";

    @LocalServerPort
    private int port;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        ApiTestSupport.configureHttps(port);
    }

    @AfterEach
    void deleteTheTestOrders() {
        orderRepository.deleteAll(orderRepository.findAll().stream()
                .filter(order -> TEST_EMAIL.equals(order.getCustomerEmail()))
                .toList());
        // The addresses are loaded lazily, so they are changed inside a transaction
        transactionTemplate.executeWithoutResult(status -> userRepository.findByEmail("customer@kombo.com")
                .ifPresent(customer -> customer.removeAddress(TEST_ADDRESS)));
        userRepository.findByEmail(OTHER_CUSTOMER).ifPresent(userRepository::delete);
    }

    @Test
    void aCustomerPlacesAHomeDeliveryAndFindsItInTheirHistory() {
        String token = ApiTestSupport.login("customer@kombo.com", "customer");
        int customerId = given().cookie(JwtService.COOKIE_NAME, token).when().get("/api/v1/auth/me")
                .then().statusCode(200).extract().path("id");
        int burgerId = productId("Hamburguesa clásica");
        float deliveryCost = given().when().get("/api/v1/settings")
                .then().statusCode(200).extract().path("deliveryCost");

        String location = given().cookie(JwtService.COOKIE_NAME, token).contentType(ContentType.JSON)
                .body(order(burgerId, 2, "DELIVERY", "\"" + TEST_ADDRESS + "\"", "CASH"))
                .when().post("/api/v1/orders")
                .then().statusCode(201)
                .header("Location", containsString("/api/v1/orders/"))
                .body("userId", equalTo(customerId))
                .body("lines[0].productName", equalTo("Hamburguesa clásica"))
                .body("lines[0].unitPrice", equalTo(8.5f))
                .body("subtotal", equalTo(17.0f))
                .body("deliveryCost", equalTo(deliveryCost))
                .body("total", equalTo(17.0f + deliveryCost))
                .body("status", equalTo("IN_PREPARATION"))
                .body("paid", equalTo(false))
                .extract().header("Location");
        int orderId = Integer.parseInt(location.substring(location.lastIndexOf('/') + 1));

        given().cookie(JwtService.COOKIE_NAME, token).when().get(location)
                .then().statusCode(200)
                .body("id", equalTo(orderId))
                .body("orderNumber", equalTo(1000 + orderId));
        given().cookie(JwtService.COOKIE_NAME, token).when().get("/api/v1/users/me/orders")
                .then().statusCode(200)
                .body("content.id", hasItem(orderId));
    }

    @Test
    void aCustomerReadsTheirHistoryAndKeepsTheNewAddress() {
        String token = ApiTestSupport.login("customer@kombo.com", "customer");
        int customerId = given().cookie(JwtService.COOKIE_NAME, token).when().get("/api/v1/auth/me")
                .then().extract().path("id");
        int orderId = given().cookie(JwtService.COOKIE_NAME, token).contentType(ContentType.JSON)
                .body(order(productId("Agua"), 1, "DELIVERY", "\"" + TEST_ADDRESS + "\"", "CARD"))
                .when().post("/api/v1/orders")
                .then().statusCode(201).extract().path("id");

        // The newest order comes first, and the history only has orders of the customer
        given().cookie(JwtService.COOKIE_NAME, token).queryParam("size", 4)
                .when().get("/api/v1/users/me/orders")
                .then().statusCode(200)
                .body("content[0].id", equalTo(orderId))
                .body("content[0].lines[0].productName", equalTo("Agua"))
                .body("content.userId", everyItem(equalTo(customerId)))
                .body("page.size", equalTo(4));
        // The new address is now in the profile, to be chosen in the next checkout
        given().cookie(JwtService.COOKIE_NAME, token).when().get("/api/v1/auth/me")
                .then().body("addresses", hasItem(TEST_ADDRESS));
    }

    @Test
    void theHistoryNeedsASessionAndOnlyTheOwnerReadsAnOrder() {
        given().when().get("/api/v1/users/me/orders").then().statusCode(401);

        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        int orderOfTheCustomer = given().cookie(JwtService.COOKIE_NAME, customer)
                .when().get("/api/v1/users/me/orders")
                .then().extract().path("content[0].id");
        given().contentType(ContentType.JSON)
                .body("{\"name\":\"Otro\",\"email\":\"" + OTHER_CUSTOMER + "\",\"password\":\"secret-password\"}")
                .when().post("/api/v1/users").then().statusCode(201);
        String other = ApiTestSupport.login(OTHER_CUSTOMER, "secret-password");

        given().cookie(JwtService.COOKIE_NAME, other).when().get("/api/v1/orders/{id}", orderOfTheCustomer)
                .then().statusCode(403);
        given().cookie(JwtService.COOKIE_NAME, other).when().get("/api/v1/users/me/orders")
                .then().statusCode(200)
                .body("page.totalElements", equalTo(0));
    }

    @Test
    void anAnonymousUserPlacesAnOrderPaidByCard() {
        given().contentType(ContentType.JSON)
                .body(order(productId("Agua"), 1, "TAKE_AWAY", "null", "CARD"))
                .when().post("/api/v1/orders")
                .then().statusCode(201)
                .header("Location", containsString("/api/v1/orders/"))
                .body("userId", equalTo(null))
                .body("deliveryCost", equalTo(0))
                .body("paid", equalTo(true));
    }

    // The PDF ticket: the anonymous customer opens it with the code of their order; the employees open any ticket
    @Test
    void theTicketIsAPdfForTheCodeOfTheOrderOrTheStaff() {
        Response placed = given().contentType(ContentType.JSON)
                .body(order(productId("Agua"), 2, "TAKE_AWAY", "null", "CARD"))
                .when().post("/api/v1/orders")
                .then().statusCode(201)
                .body("ticketCode", hasLength(36))
                .extract().response();
        int id = placed.path("id");
        int orderNumber = placed.path("orderNumber");
        String code = placed.path("ticketCode");

        byte[] pdf = given().queryParam("code", code).when().get("/api/v1/orders/{id}/ticket", id)
                .then().statusCode(200)
                .contentType("application/pdf")
                .header("Content-Disposition", equalTo("inline; filename=\"ticket-" + orderNumber + ".pdf\""))
                .extract().asByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");

        given().when().get("/api/v1/orders/{id}/ticket", id).then().statusCode(401);
        given().queryParam("code", "wrong-code").when().get("/api/v1/orders/{id}/ticket", id).then().statusCode(401);
        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        given().cookie(JwtService.COOKIE_NAME, customer).when().get("/api/v1/orders/{id}/ticket", id)
                .then().statusCode(403);
        String employee = ApiTestSupport.login("employee@kombo.com", "employee");
        given().cookie(JwtService.COOKIE_NAME, employee).when().get("/api/v1/orders/{id}/ticket", id)
                .then().statusCode(200)
                .contentType("application/pdf");
        given().cookie(JwtService.COOKIE_NAME, employee).when().get("/api/v1/orders/{id}/ticket", 999999)
                .then().statusCode(404);
    }

    // A customer opens the ticket of their own orders with their session
    @Test
    void aCustomerOpensTheTicketOfTheirOrder() {
        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        int id = placeOrderAs(customer, "CASH");

        given().cookie(JwtService.COOKIE_NAME, customer).when().get("/api/v1/orders/{id}/ticket", id)
                .then().statusCode(200)
                .contentType("application/pdf");
    }

    @Test
    void anOrderWithoutAddressOrWithWrongDataReturns400() {
        given().contentType(ContentType.JSON)
                .body(order(productId("Agua"), 1, "DELIVERY", "null", "CARD"))
                .when().post("/api/v1/orders")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("detail", containsString("deliveryAddress"));

        given().contentType(ContentType.JSON)
                .body("{\"lines\":[],\"deliveryType\":\"EAT_IN\",\"paymentMethod\":\"CARD\",\"customerName\":\"\","
                        + "\"customerEmail\":\"not-an-email\",\"customerPhone\":\"12\"}")
                .when().post("/api/v1/orders")
                .then().statusCode(400)
                .body("detail", containsString("lines:"))
                .body("detail", containsString("customerEmail:"))
                .body("detail", containsString("customerPhone:"));
    }

    @Test
    void theAdministratorCannotPlaceOrders() {
        String token = ApiTestSupport.login("admin@kombo.com", "admin");

        given().cookie(JwtService.COOKIE_NAME, token).contentType(ContentType.JSON)
                .body(order(productId("Agua"), 1, "EAT_IN", "null", "CARD"))
                .when().post("/api/v1/orders")
                .then().statusCode(403);
    }

    @Test
    void onlyTheAdministratorChangesTheDeliveryCost() {
        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        given().cookie(JwtService.COOKIE_NAME, customer).contentType(ContentType.JSON)
                .body("{\"deliveryCost\":1.00,\"cancellationFeePercent\":80}")
                .when().put("/api/v1/settings")
                .then().statusCode(403);

        String admin = ApiTestSupport.login("admin@kombo.com", "admin");
        float previous = given().when().get("/api/v1/settings").then().extract().path("deliveryCost");
        int previousPercent = given().when().get("/api/v1/settings").then().extract().path("cancellationFeePercent");
        try {
            given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                    .body("{\"deliveryCost\":3.10,\"cancellationFeePercent\":50}")
                    .when().put("/api/v1/settings")
                    .then().statusCode(200)
                    .body("deliveryCost", equalTo(3.1f))
                    .body("freeDeliveryThreshold", equalTo(25.0f))
                    .body("cancellationFeePercent", equalTo(50));
            given().contentType(ContentType.JSON)
                    .body(order(productId("Agua"), 1, "DELIVERY", "\"Calle Mayor 1\"", "CARD"))
                    .when().post("/api/v1/orders")
                    .then().statusCode(201)
                    .body("deliveryCost", equalTo(3.1f));
            given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                    .body("{\"deliveryCost\":-1,\"cancellationFeePercent\":80}")
                    .when().put("/api/v1/settings")
                    .then().statusCode(400);
            given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                    .body("{\"deliveryCost\":3.10,\"cancellationFeePercent\":101}")
                    .when().put("/api/v1/settings")
                    .then().statusCode(400);
        } finally {
            given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                    .body("{\"deliveryCost\":" + previous + ",\"cancellationFeePercent\":" + previousPercent + "}")
                    .when().put("/api/v1/settings")
                    .then().statusCode(200);
        }
    }

    @Test
    void thePhoneIsOptionalExceptForHomeDeliveries() {
        int water = productId("Agua");
        given().contentType(ContentType.JSON)
                .body(withoutPhone(order(water, 1, "TAKE_AWAY", "null", "CASH")))
                .when().post("/api/v1/orders")
                .then().statusCode(201)
                .body("customerPhone", equalTo(null));
        given().contentType(ContentType.JSON)
                .body(withoutPhone(order(water, 1, "DELIVERY", "\"Calle Mayor 1\"", "CASH")))
                .when().post("/api/v1/orders")
                .then().statusCode(400)
                .body("detail", equalTo("customerPhone: is required for home deliveries"));
    }

    // Cancellation by the customer

    @Test
    void aCustomerCancelsTheirOrderInPreparationWithoutAFee() {
        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        int id = placeOrderAs(customer, "CARD");

        cancelAs(customer, id)
                .then().statusCode(200)
                .body("status", equalTo("CANCELLED"))
                .body("paid", equalTo(true))
                .body("cancellationFee", equalTo(0));
        // Once it is cancelled it cannot be cancelled again
        cancelAs(customer, id).then().statusCode(409);
    }

    @Test
    void aCustomerWhoCancelsAPaidReadyOrderPaysThePercentageOfTheSettings() {
        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        int id = placeOrderAs(customer, "CARD");
        given().cookie(JwtService.COOKIE_NAME, ApiTestSupport.login("employee@kombo.com", "employee"))
                .contentType(ContentType.JSON).body("{\"status\":\"READY\"}")
                .when().patch("/api/v1/orders/{id}", id)
                .then().statusCode(200);
        int percent = given().when().get("/api/v1/settings").then().extract().path("cancellationFeePercent");

        var cancelled = cancelAs(customer, id).then().statusCode(200).extract().jsonPath();

        BigDecimal total = new BigDecimal(cancelled.getString("total"));
        BigDecimal expected = total.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        assertThat(new BigDecimal(cancelled.getString("cancellationFee"))).isEqualByComparingTo(expected);
    }

    @Test
    void aCustomerOnlyCancelsTheirOwnOrdersAndCannotChangeThemOtherwise() {
        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        int anonymous = given().contentType(ContentType.JSON)
                .body(order(productId("Agua"), 1, "TAKE_AWAY", "null", "CASH"))
                .when().post("/api/v1/orders")
                .then().statusCode(201).extract().path("id");
        int own = placeOrderAs(customer, "CASH");

        cancelAs(customer, anonymous).then().statusCode(403);
        given().cookie(JwtService.COOKIE_NAME, customer).contentType(ContentType.JSON)
                .body("{\"status\":\"READY\"}")
                .when().patch("/api/v1/orders/{id}", own)
                .then().statusCode(403);
        given().contentType(ContentType.JSON).body("{\"status\":\"CANCELLED\"}")
                .when().patch("/api/v1/orders/{id}", own)
                .then().statusCode(401);
    }

    // Open kombos and sizes

    @Test
    void anOrderKeepsTheSizeAndTheChoicesAndTheServerCalculatesThePrice() {
        OpenKombo kombo = OpenKombo.read();
        float large = given().when().get("/api/v1/settings").then().extract().path("largeSupplement");
        // The client sends a price of 0.01, which is ignored
        String line = """
                {"productId":%d,"quantity":2,"size":"LARGE","unitPrice":0.01,
                 "choices":[{"groupId":%d,"productId":%d},{"groupId":%d,"productId":%d}]}
                """.formatted(kombo.id(), kombo.burgerGroup(), productId("Hamburguesa de pollo"), kombo.drinkGroup(),
                productId("Agua"));

        Response response = given().contentType(ContentType.JSON).body(orderWithLines(line))
                .when().post("/api/v1/orders");

        response.then().statusCode(201)
                .body("lines[0].key", startsWith(kombo.id() + "|LARGE|"))
                .body("lines[0].size", equalTo("LARGE"))
                .body("lines[0].sizeSupplement", equalTo(large))
                .body("lines[0].choices.groupName", contains("Hamburguesa", "Bebida"))
                .body("lines[0].choices.productName", contains("Hamburguesa de pollo", "Agua"));
        BigDecimal unitPrice = new BigDecimal(response.path("lines[0].unitPrice").toString());
        assertThat(unitPrice).isEqualByComparingTo(kombo.price().add(new BigDecimal(Float.toString(large))));
        assertThat(new BigDecimal(response.path("subtotal").toString()))
                .isEqualByComparingTo(unitPrice.multiply(BigDecimal.valueOf(2)));
        // The employees read the same lines in the dashboard
        int id = response.path("id");
        String employee = ApiTestSupport.login("employee@kombo.com", "employee");
        given().cookie(JwtService.COOKIE_NAME, employee).when().get("/api/v1/orders/{id}", id)
                .then().statusCode(200)
                .body("lines[0].size", equalTo("LARGE"))
                .body("lines[0].choices.productName", contains("Hamburguesa de pollo", "Agua"));
    }

    @Test
    void anOrderWithoutChoicesGetsTheDefaultProductsAndTheSmallSize() {
        OpenKombo kombo = OpenKombo.read();

        given().contentType(ContentType.JSON).body(order(kombo.id(), 1, "TAKE_AWAY", "null", "CARD"))
                .when().post("/api/v1/orders")
                .then().statusCode(201)
                .body("lines[0].size", equalTo("SMALL"))
                .body("lines[0].sizeSupplement", equalTo(0.0f))
                .body("lines[0].unitPrice", equalTo(kombo.price().floatValue()))
                .body("lines[0].choices.productName", contains("Hamburguesa clásica", "Refresco de cola"));
    }

    @Test
    void aWrongChoiceOrSizeReturns400() {
        OpenKombo kombo = OpenKombo.read();
        String fries = """
                {"productId":%d,"quantity":1,"choices":[{"groupId":%d,"productId":%d}]}
                """.formatted(kombo.id(), kombo.drinkGroup(), productId("Patatas fritas"));
        String sizedBurger = """
                {"productId":%d,"quantity":1,"size":"LARGE"}
                """.formatted(productId("Hamburguesa clásica"));

        given().contentType(ContentType.JSON).body(orderWithLines(fries))
                .when().post("/api/v1/orders")
                .then().statusCode(400)
                .body("detail", containsString("is not an option of slot 'Bebida'"));
        given().contentType(ContentType.JSON).body(orderWithLines(sizedBurger))
                .when().post("/api/v1/orders")
                .then().statusCode(400)
                .body("detail", containsString("has no sizes"));
    }

    // The sample orders were placed as before the sizes: their lines have no size or choices and are still read
    @Test
    void theOldOrdersHaveNoSizeOrChoices() {
        String token = ApiTestSupport.login("customer@kombo.com", "customer");

        given().cookie(JwtService.COOKIE_NAME, token).queryParam("size", 50).when().get("/api/v1/users/me/orders")
                .then().statusCode(200)
                .body("content.lines.flatten().find { it.productName == 'Kombo clásico' }.size", equalTo(null))
                .body("content.lines.flatten().find { it.productName == 'Kombo clásico' }.choices", empty());
    }

    // Customization

    // A burger without lettuce and with 2 bacon: the server keeps the changes and adds the price of the extras
    @Test
    void anOrderKeepsTheChangesOfTheCustomerAndThePriceOfTheExtras() {
        int burger = productId("Hamburguesa clásica");
        Response detail = given().when().get("/api/v1/products/{id}", burger);
        int lettuce = detail.path("ingredients.find { it.name == 'Lechuga' }.id");
        int bacon = detail.path("extras.find { it.name == 'Bacon' }.ingredientId");
        BigDecimal baconPrice = new BigDecimal(detail.path("extras.find { it.name == 'Bacon' }.price").toString());
        String line = """
                {"productId":%d,"quantity":1,"customization":{"removedIngredientIds":[%d],
                 "added":[{"groupId":null,"ingredientId":%d,"units":2}]}}
                """.formatted(burger, lettuce, bacon);

        Response response = given().contentType(ContentType.JSON).body(orderWithLines(line))
                .when().post("/api/v1/orders");

        response.then().statusCode(201)
                .body("lines[0].key", equalTo(burger + "||[+" + bacon + "x2,-" + lettuce + "]"))
                .body("lines[0].changes.kind", contains("REMOVED", "EXTRA"))
                .body("lines[0].changes.ingredientName", contains("Lechuga", "Bacon"))
                .body("lines[0].changes.units", contains(0, 2));
        assertThat(new BigDecimal(response.path("lines[0].unitPrice").toString()))
                .isEqualByComparingTo(new BigDecimal("8.50").add(baconPrice.multiply(BigDecimal.valueOf(2))));
        assertThat(new BigDecimal(response.path("lines[0].customizationSupplement").toString()))
                .isEqualByComparingTo(baconPrice.multiply(BigDecimal.valueOf(2)));
    }

    @Test
    void aChangeThatTheProductDoesNotAllowReturns400() {
        int burger = productId("Hamburguesa clásica");
        int bacon = given().when().get("/api/v1/products/{id}", burger)
                .then().extract().path("extras.find { it.name == 'Bacon' }.ingredientId");
        String water = """
                {"productId":%d,"quantity":1,"customization":{"removedIngredientIds":[%d]}}
                """.formatted(productId("Agua"), bacon);
        String tooMuchBacon = """
                {"productId":%d,"quantity":1,"customization":{"added":[{"ingredientId":%d,"units":9}]}}
                """.formatted(burger, bacon);

        given().contentType(ContentType.JSON).body(orderWithLines(water))
                .when().post("/api/v1/orders")
                .then().statusCode(400)
                .body("detail", containsString("cannot be customized"));
        given().contentType(ContentType.JSON).body(orderWithLines(tooMuchBacon))
                .when().post("/api/v1/orders")
                .then().statusCode(400)
                .body("detail", containsString("is not an extra"));
    }

    // The sample open kombo "Kombo a tu gusto": its id, price and the ids of its two slots
    private record OpenKombo(int id, BigDecimal price, int burgerGroup, int drinkGroup) {

        static OpenKombo read() {
            int id = productId("Kombo a tu gusto");
            Response detail = given().when().get("/api/v1/products/{id}", id);
            return new OpenKombo(id, new BigDecimal(detail.path("price").toString()),
                    detail.path("choiceGroups.find { it.name == 'Hamburguesa' }.id"),
                    detail.path("choiceGroups.find { it.name == 'Bebida' }.id"));
        }
    }

    private static String orderWithLines(String lines) {
        return """
                {"lines":[%s],"deliveryType":"TAKE_AWAY","paymentMethod":"CARD","customerName":"Ana Pérez",
                 "customerEmail":"%s","customerPhone":"600123456"}
                """.formatted(lines, TEST_EMAIL);
    }

    private static int placeOrderAs(String token, String payment) {
        return given().cookie(JwtService.COOKIE_NAME, token).contentType(ContentType.JSON)
                .body(order(productId("Agua"), 2, "TAKE_AWAY", "null", payment))
                .when().post("/api/v1/orders")
                .then().statusCode(201).extract().path("id");
    }

    private static Response cancelAs(String token, int id) {
        return given().cookie(JwtService.COOKIE_NAME, token).contentType(ContentType.JSON)
                .body("{\"status\":\"CANCELLED\"}")
                .when().patch("/api/v1/orders/{id}", id);
    }

    private static String withoutPhone(String order) {
        return order.replace("\"customerPhone\":\"600123456\"", "\"customerPhone\":\"\"");
    }

    private static int productId(String name) {
        return given().queryParam("size", 50).when().get("/api/v1/products")
                .then().statusCode(200)
                .extract().path("content.find { it.name == '" + name + "' }.id");
    }

    private static String order(int productId, int quantity, String deliveryType, String address, String payment) {
        return """
                {"lines":[{"productId":%d,"quantity":%d}],"deliveryType":"%s","deliveryAddress":%s,
                 "paymentMethod":"%s","customerName":"Ana Pérez","customerEmail":"%s",
                 "customerPhone":"600123456"}
                """.formatted(productId, quantity, deliveryType, address, payment, TEST_EMAIL);
    }
}
