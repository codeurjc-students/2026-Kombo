package es.urjc.kombo.controller;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import es.urjc.kombo.TestcontainersConfiguration;
import es.urjc.kombo.security.JwtService;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;

// System tests of the sales (/api/v1/admin/sales): real server over HTTPS and database with the sample data, which
// has orders of the last two months
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AdminSalesApiIT {

    private static final String PATH = "/api/v1/admin/sales";

    @LocalServerPort
    private int port;

    private String admin;

    @BeforeEach
    void setUp() {
        ApiTestSupport.configureHttps(port);
        admin = ApiTestSupport.login("admin@kombo.com", "admin");
    }

    @Test
    void theSampleDataHasSalesEveryDayOfTheLastTwoMonths() {
        LocalDate yesterday = LocalDate.now().minusDays(1);

        given().cookie(JwtService.COOKIE_NAME, admin)
                .queryParam("from", yesterday.minusDays(59).toString()).queryParam("to", yesterday.toString())
                .when().get(PATH)
                .then().statusCode(200)
                .body("groupBy", equalTo("DAY"))
                .body("sales", hasSize(60))
                .body("sales[59].date", equalTo(yesterday.toString()))
                .body("sales", everyItem(not(hasKey("hour"))))
                .body("sales.orders", everyItem(greaterThan(0)))
                .body("topProducts", hasSize(5))
                .body("summary.expenses", greaterThan(0f))
                .body("summary.profit", greaterThan(0f));
    }

    @Test
    void theHoursOfADayAddUpItsSummary() {
        String yesterday = LocalDate.now().minusDays(1).toString();

        JsonPath report = given().cookie(JwtService.COOKIE_NAME, admin)
                .queryParam("from", yesterday).queryParam("to", yesterday).queryParam("groupBy", "HOUR")
                .when().get(PATH)
                .then().statusCode(200)
                .body("sales", everyItem(not(hasKey("date"))))
                .extract().jsonPath();

        assertThat(report.getInt("sales.sum { it.orders }")).isEqualTo(report.getInt("summary.orders"));
        assertThat(report.getList("sales.hour", Integer.class)).isSorted().allMatch(hour -> hour >= 0 && hour < 24);
    }

    // Only a paid order counts, and it stops counting when it is cancelled
    @Test
    void aPaidOrderCountsUntilItIsCancelled() {
        int before = ordersOfToday();
        placeOrder("CASH");
        assertThat(ordersOfToday()).isEqualTo(before);

        int paid = placeOrder("CARD");
        assertThat(ordersOfToday()).isEqualTo(before + 1);

        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON).body("{\"status\":\"CANCELLED\"}")
                .when().patch("/api/v1/orders/{id}", paid)
                .then().statusCode(200);
        assertThat(ordersOfToday()).isEqualTo(before);
    }

    @Test
    void wrongParametersReturn400() {
        given().cookie(JwtService.COOKIE_NAME, admin)
                .queryParam("from", "2026-12-20").queryParam("to", "2026-12-14").when().get(PATH)
                .then().statusCode(400).body("detail", containsString("from"));
        given().cookie(JwtService.COOKIE_NAME, admin).queryParam("from", "ayer").when().get(PATH)
                .then().statusCode(400);
        given().cookie(JwtService.COOKIE_NAME, admin).queryParam("groupBy", "MONTH").when().get(PATH)
                .then().statusCode(400);
    }

    @Test
    void onlyTheAdministratorSeesTheSales() {
        given().when().get(PATH).then().statusCode(401);
        given().cookie(JwtService.COOKIE_NAME, ApiTestSupport.login("employee@kombo.com", "employee"))
                .when().get(PATH).then().statusCode(403);
        given().cookie(JwtService.COOKIE_NAME, ApiTestSupport.login("customer@kombo.com", "customer"))
                .when().get(PATH).then().statusCode(403);
    }

    private int ordersOfToday() {
        String today = LocalDate.now().toString();
        return given().cookie(JwtService.COOKIE_NAME, admin).queryParam("from", today).queryParam("to", today)
                .when().get(PATH)
                .then().statusCode(200).extract().path("summary.orders");
    }

    private static int placeOrder(String paymentMethod) {
        int water = given().queryParam("search", "Agua").when().get("/api/v1/products")
                .then().statusCode(200).extract().path("content.find { it.name == 'Agua' }.id");
        return given().contentType(ContentType.JSON)
                .body("""
                        {"lines":[{"productId":%d,"quantity":1}],"deliveryType":"TAKE_AWAY",
                         "paymentMethod":"%s","customerName":"Ana Pérez","customerEmail":"sales@example.com"}
                        """.formatted(water, paymentMethod))
                .when().post("/api/v1/orders")
                .then().statusCode(201).extract().path("id");
    }
}
