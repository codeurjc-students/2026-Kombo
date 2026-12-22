package es.urjc.kombo.controller;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import es.urjc.kombo.TestcontainersConfiguration;
import es.urjc.kombo.security.JwtService;
import io.restassured.http.ContentType;

// System tests of the inventory (/api/v1/admin/ingredients): real server over HTTPS and database with the sample
// data. The stock changed in a test is put back after it, so the other tests find the sample data.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AdminIngredientApiIT {

    private static final String PATH = "/api/v1/admin/ingredients";

    @LocalServerPort
    private int port;

    private String admin;

    // Stock of each sample ingredient changed by a test, to put it back
    private final Map<Integer, Integer> changedStock = new HashMap<>();

    @BeforeEach
    void setUp() {
        ApiTestSupport.configureHttps(port);
        admin = ApiTestSupport.login("admin@kombo.com", "admin");
    }

    @AfterEach
    void putBackTheStock() {
        changedStock.forEach(this::setStock);
    }

    @Test
    void theAdministratorCreatesChangesAndDeletesAnIngredient() {
        String location = given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                .body("{\"name\":\" Cebolla morada \",\"unit\":\"g\",\"stock\":500,\"alertLimit\":100,"
                        + "\"unitCost\":0.0025}")
                .when().post(PATH)
                .then().statusCode(201)
                .header("Location", containsString(PATH + "/"))
                .body("name", equalTo("Cebolla morada"))
                .body("lowStock", equalTo(false))
                .extract().header("Location");
        int id = Integer.parseInt(location.substring(location.lastIndexOf('/') + 1));

        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                .body("{\"name\":\"Cebolla\",\"unit\":\"g\",\"stock\":80,\"alertLimit\":100,\"unitCost\":0.003}")
                .when().put(PATH + "/{id}", id)
                .then().statusCode(200)
                .body("name", equalTo("Cebolla"))
                .body("lowStock", equalTo(true))
                .body("unitCost", equalTo(0.003f));
        // The administrator reads the same inventory as the employees, also with the filter
        given().cookie(JwtService.COOKIE_NAME, admin)
                .queryParam("lowStock", true).queryParam("size", 100).when().get("/api/v1/ingredients")
                .then().statusCode(200)
                .body("content.name", hasItem("Cebolla"));
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON).body("{\"stock\":300}")
                .when().patch(PATH + "/{id}", id)
                .then().statusCode(200)
                .body("stock", equalTo(300))
                .body("lowStock", equalTo(false));

        given().cookie(JwtService.COOKIE_NAME, admin).when().delete(PATH + "/{id}", id)
                .then().statusCode(204);
        given().cookie(JwtService.COOKIE_NAME, admin).when().get(PATH + "/{id}", id)
                .then().statusCode(404);
    }

    @Test
    void wrongDataReturns400AndAnIngredientInUseCannotBeDeleted() {
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                .body("{\"name\":\" \",\"unit\":\"g\",\"stock\":-1,\"alertLimit\":0,\"unitCost\":-1}")
                .when().post(PATH)
                .then().statusCode(400)
                .body("detail", containsString("name"))
                .body("detail", containsString("stock"))
                .body("detail", containsString("unitCost"));
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON).body("{}")
                .when().patch(PATH + "/{id}", ingredientId("Lechuga"))
                .then().statusCode(400);

        int bread = ingredientId("Pan de hamburguesa");
        given().cookie(JwtService.COOKIE_NAME, admin).when().delete(PATH + "/{id}", bread)
                .then().statusCode(409)
                .body("products.name", hasItem("Hamburguesa clásica"));
    }

    @Test
    void anOrderTakesItsIngredientsFromTheStock() {
        int bread = ingredientId("Pan de hamburguesa");
        int before = stockOf(bread);
        changedStock.put(bread, before);

        given().contentType(ContentType.JSON)
                .body("""
                        {"lines":[{"productId":%d,"quantity":2}],"deliveryType":"TAKE_AWAY",
                         "paymentMethod":"CARD","customerName":"Ana Pérez","customerEmail":"inventory@example.com"}
                        """.formatted(productId("Hamburguesa clásica")))
                .when().post("/api/v1/orders")
                .then().statusCode(201);

        assertThat(stockOf(bread)).isEqualTo(before - 2);
    }

    // Without water bottles the water leaves the menu (and is marked as out of stock for the administrator); it
    // comes back when the administrator writes the stock again
    @Test
    void aProductWithoutStockLeavesTheMenuUntilThereIsStockAgain() {
        int bottles = ingredientId("Botella de agua");
        int water = productId("Agua");
        changedStock.put(bottles, stockOf(bottles));

        setStock(bottles, 0);

        given().when().get("/api/v1/products/{id}", water).then().statusCode(404);
        given().cookie(JwtService.COOKIE_NAME, admin).when().get("/api/v1/admin/products/{id}", water)
                .then().statusCode(200)
                .body("active", equalTo(false))
                .body("outOfStock", equalTo(true));
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON).body("{\"active\":true}")
                .when().patch("/api/v1/admin/products/{id}", water)
                .then().statusCode(409)
                .body("ingredients", hasItem("Botella de agua"));

        setStock(bottles, 100);

        given().when().get("/api/v1/products/{id}", water).then().statusCode(200);
    }

    @Test
    void onlyTheAdministratorManagesTheInventory() {
        given().when().get(PATH).then().statusCode(401);
        String employee = ApiTestSupport.login("employee@kombo.com", "employee");
        given().cookie(JwtService.COOKIE_NAME, employee).when().get(PATH).then().statusCode(403);
        given().cookie(JwtService.COOKIE_NAME, admin).queryParam("size", 100).when().get(PATH)
                .then().statusCode(200)
                .body("content.find { it.name == 'Bacon' }.lowStock", equalTo(true))
                .body("content[0].name", equalTo("Bacon"));
    }

    // The read only inventory of the employees (the administrator can read it too): the ones that need stock first
    @Test
    void employeesReadTheInventoryButCannotChangeIt() {
        String employee = ApiTestSupport.login("employee@kombo.com", "employee");
        // Bacon is below its alert limit in the sample data. The ones that need stock come first (other tests may
        // have used some ingredients, so only the order of the groups is checked)
        List<Map<String, Object>> inventory = given().cookie(JwtService.COOKIE_NAME, employee)
                .queryParam("size", 100).when().get("/api/v1/ingredients")
                .then().statusCode(200)
                .body("page.totalElements", greaterThanOrEqualTo(17))
                .extract().path("content");
        List<Boolean> needStock = inventory.stream().map(AdminIngredientApiIT::needsStock).toList();
        assertThat(needStock).isSortedAccordingTo(Comparator.reverseOrder());
        assertThat(inventory.get(0).get("name")).isIn(inventory.stream().filter(AdminIngredientApiIT::needsStock)
                .map(ingredient -> ingredient.get("name")).toList());
        List<Map<String, Object>> lowOnes = given().cookie(JwtService.COOKIE_NAME, employee)
                .queryParam("lowStock", true).queryParam("size", 100).when().get("/api/v1/ingredients")
                .then().statusCode(200)
                .body("content.name", hasItem("Bacon"))
                .extract().path("content");
        assertThat(lowOnes).allMatch(AdminIngredientApiIT::needsStock);
        assertThat(lowOnes).hasSize((int) needStock.stream().filter(Boolean::booleanValue).count());
        given().cookie(JwtService.COOKIE_NAME, admin).when().get("/api/v1/ingredients").then().statusCode(200);
        given().cookie(JwtService.COOKIE_NAME, employee).contentType(ContentType.JSON).body("{\"stock\":0}")
                .when().patch(PATH + "/{id}", ingredientId("Bacon"))
                .then().statusCode(403);

        String customer = ApiTestSupport.login("customer@kombo.com", "customer");
        given().cookie(JwtService.COOKIE_NAME, customer).when().get("/api/v1/ingredients").then().statusCode(403);
        given().when().get("/api/v1/ingredients").then().statusCode(401);
    }

    private static boolean needsStock(Map<String, Object> ingredient) {
        return Boolean.TRUE.equals(ingredient.get("lowStock")) || Integer.valueOf(0).equals(ingredient.get("stock"));
    }

    private void setStock(int id, int stock) {
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON).body("{\"stock\":" + stock + "}")
                .when().patch(PATH + "/{id}", id)
                .then().statusCode(200);
    }

    private int stockOf(int id) {
        return given().cookie(JwtService.COOKIE_NAME, admin).when().get(PATH + "/{id}", id)
                .then().statusCode(200).extract().path("stock");
    }

    private int ingredientId(String name) {
        return given().cookie(JwtService.COOKIE_NAME, admin).queryParam("size", 100).when().get(PATH)
                .then().statusCode(200)
                .extract().path("content.find { it.name == '" + name + "' }.id");
    }

    private static int productId(String name) {
        return given().queryParam("size", 50).when().get("/api/v1/products")
                .then().statusCode(200)
                .extract().path("content.find { it.name == '" + name + "' }.id");
    }
}
