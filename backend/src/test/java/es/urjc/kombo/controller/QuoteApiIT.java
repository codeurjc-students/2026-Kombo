package es.urjc.kombo.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import es.urjc.kombo.TestcontainersConfiguration;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

// System tests of the prices of the cart (POST /api/v1/quotes): real server over HTTPS and database with the sample
// data. Nothing is saved, so nothing has to be deleted afterwards.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class QuoteApiIT {

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUp() {
        ApiTestSupport.configureHttps(port);
    }

    // The cart of an anonymous user: the server prices it and gives each line its key (product + size + choices)
    @Test
    void anAnonymousUserGetsThePricesOfTheCart() {
        int water = productId("Agua");
        int burger = productId("Hamburguesa clásica");
        float medium = given().when().get("/api/v1/settings").then().extract().path("mediumSupplement");
        String body = """
                {"lines":[{"productId":%d,"quantity":2,"size":"MEDIUM","unitPrice":0.01},
                          {"productId":%d,"quantity":1}]}
                """.formatted(water, burger);

        given().contentType(ContentType.JSON).body(body)
                .when().post("/api/v1/quotes")
                .then().statusCode(200)
                .body("lines.key", contains(water + "|MEDIUM|", burger + "||"))
                // The lines are not saved: they have no id
                .body("lines[0].id", equalTo(null))
                .body("lines[1].productName", equalTo("Hamburguesa clásica"))
                .body("lines[0].sizeSupplement", equalTo(medium))
                .body("lines[0].unitPrice", equalTo(1.5f + medium))
                .body("lines[1].size", equalTo(null))
                .body("lines[1].unitPrice", equalTo(8.5f))
                .body("warnings", empty());
    }

    // "Repetir pedido" of an old order: a line without size or choices gets the small size and the default products, a
    // choice that is no longer valid is
    // replaced by the default one and a product that does not exist is left out, with a warning for each
    @Test
    void aQuoteRepairsTheLinesOfAnOldOrderWithWarnings() {
        int kombo = productId("Kombo a tu gusto");
        int drinkGroup = given().when().get("/api/v1/products/{id}", kombo)
                .then().extract().path("choiceGroups.find { it.name == 'Bebida' }.id");
        String body = """
                {"lines":[{"productId":%d,"quantity":1},
                          {"productId":%d,"quantity":1,"choices":[{"groupId":%d,"productId":%d}]},
                          {"productId":999999,"quantity":1}]}
                """.formatted(productId("Kombo clásico"), kombo, drinkGroup, productId("Patatas fritas"));

        Response quote = given().contentType(ContentType.JSON).body(body).when().post("/api/v1/quotes");

        quote.then().statusCode(200)
                .body("lines", hasSize(2))
                .body("lines[0].size", equalTo("SMALL"))
                // A kombo of the sample data without choices: the default product of each of its three slots
                .body("lines[0].choices.productName", contains("Hamburguesa clásica", "Patatas fritas",
                        "Refresco de cola"))
                .body("lines[1].choices.productName", contains("Hamburguesa clásica", "Refresco de cola"))
                .body("warnings", hasSize(2))
                .body("warnings[0]", containsString("se ha cambiado por «Refresco de cola»"))
                .body("warnings[1]", containsString("ya no está en la carta"));
    }

    @Test
    void anEmptyQuoteReturns400() {
        given().contentType(ContentType.JSON).body("{\"lines\":[]}")
                .when().post("/api/v1/quotes")
                .then().statusCode(400);
    }

    // The syrup of the ice cream: 1 included and each one more pays the price of the group; the burger of a kombo
    // with an extra adds its price to the kombo
    @Test
    void theChangesOfTheCustomerAddTheirPrice() {
        int sundae = productId("Sundae de chocolate");
        Response detail = given().when().get("/api/v1/products/{id}", sundae);
        int group = detail.path("ingredientGroups[0].id");
        int strawberry = detail.path("ingredientGroups[0].options.find { it.name == 'Sirope de fresa' }.id");
        float extraPrice = detail.path("ingredientGroups[0].extraPrice");
        int kombo = productId("Kombo clásico");
        int burgerGroup = given().when().get("/api/v1/products/{id}", kombo)
                .then().extract().path("choiceGroups.find { it.name == 'Hamburguesa' }.id");
        int burger = productId("Hamburguesa clásica");
        int bacon = given().when().get("/api/v1/products/{id}", burger)
                .then().extract().path("extras.find { it.name == 'Bacon' }.ingredientId");
        String body = """
                {"lines":[{"productId":%d,"quantity":1,"customization":{"added":[
                            {"groupId":%d,"ingredientId":%d,"units":3}]}},
                          {"productId":%d,"quantity":1},
                          {"productId":%d,"quantity":1,"choices":[{"groupId":%d,"productId":%d,
                            "customization":{"added":[{"ingredientId":%d,"units":1}]}}]}]}
                """.formatted(sundae, group, strawberry, sundae, kombo, burgerGroup, burger, bacon);

        Response quote = given().contentType(ContentType.JSON).body(body).when().post("/api/v1/quotes");

        quote.then().statusCode(200)
                .body("lines[0].unitPrice", equalTo(3.5f + 2 * extraPrice))
                .body("lines[0].changes.ingredientName", contains("Sirope de fresa"))
                // Without changes, the ice cream has its default syrup
                .body("lines[1].unitPrice", equalTo(3.5f))
                .body("lines[1].changes.ingredientName", contains("Sirope de chocolate"))
                .body("lines[2].choices.find { it.groupName == 'Hamburguesa' }.changes.ingredientName",
                        contains("Bacon"))
                .body("warnings", empty());
        float baconPrice = given().when().get("/api/v1/products/{id}", burger)
                .then().extract().path("extras.find { it.name == 'Bacon' }.price");
        float komboPrice = given().when().get("/api/v1/products/{id}", kombo).then().extract().path("price");
        quote.then().body("lines[2].unitPrice", equalTo(komboPrice + baconPrice));
    }

    private static int productId(String name) {
        return given().queryParam("size", 50).when().get("/api/v1/products")
                .then().statusCode(200)
                .extract().path("content.find { it.name == '" + name + "' }.id");
    }
}
