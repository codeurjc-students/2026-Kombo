package es.urjc.kombo.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;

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

// System tests of the extras of the categories (GET and PUT /api/v1/admin/extras): real server over HTTPS and
// database with the sample data (3 extras of the burgers). The extras of the burgers changed here are put back after
// each test.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AdminExtraApiIT {

    @LocalServerPort
    private int port;

    private String admin;
    private List<Map<String, Object>> sampleExtras;

    @BeforeEach
    void setUp() {
        ApiTestSupport.configureHttps(port);
        admin = ApiTestSupport.login("admin@kombo.com", "admin");
        sampleExtras = given().cookie(JwtService.COOKIE_NAME, admin).queryParam("category", "Burgers")
                .when().get("/api/v1/admin/extras")
                .then().statusCode(200).extract().path("content");
    }

    @AfterEach
    void putBackTheExtrasOfTheBurgers() {
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON).body(sampleExtras)
                .when().put("/api/v1/admin/extras/Burgers")
                .then().statusCode(200);
    }

    @Test
    void theAdministratorReadsTheExtrasOfACategory() {
        given().cookie(JwtService.COOKIE_NAME, admin).queryParam("category", "Burgers")
                .when().get("/api/v1/admin/extras")
                .then().statusCode(200)
                .body("content.name", contains("Bacon", "Carne de ternera", "Queso cheddar"));
    }

    // The new extras of the burgers are offered in the detail of a burger
    @Test
    void theAdministratorReplacesTheExtrasAndTheCustomerSeesThem() {
        int burger = productId("Hamburguesa clásica");
        int cheddar = given().when().get("/api/v1/products/{id}", burger)
                .then().extract().path("ingredients.find { it.name == 'Queso cheddar' }.id");

        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                .body("[{\"ingredientId\":%d,\"quantity\":1,\"price\":0.90,\"maxUnits\":1}]".formatted(cheddar))
                .when().put("/api/v1/admin/extras/Burgers")
                .then().statusCode(200)
                .body("name", contains("Queso cheddar"))
                .body("price", contains(0.90f));

        given().when().get("/api/v1/products/{id}", burger)
                .then().statusCode(200)
                .body("extras.name", contains("Queso cheddar"))
                .body("extras.maxUnits", contains(1));
    }

    @Test
    void wrongExtrasReturn400() {
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON).body("[]")
                .when().put("/api/v1/admin/extras/Desserts")
                .then().statusCode(400)
                .body("detail", containsString("has no extras"));
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                .body("[{\"ingredientId\":999999,\"quantity\":1,\"price\":1,\"maxUnits\":1}]")
                .when().put("/api/v1/admin/extras/Burgers")
                .then().statusCode(400)
                .body("detail", containsString("does not exist"));
        given().cookie(JwtService.COOKIE_NAME, admin).contentType(ContentType.JSON)
                .body("[{\"ingredientId\":1,\"quantity\":1,\"price\":1,\"maxUnits\":0}]")
                .when().put("/api/v1/admin/extras/Burgers")
                .then().statusCode(400);
    }

    @Test
    void onlyTheAdministratorManagesTheExtras() {
        given().queryParam("category", "Burgers").when().get("/api/v1/admin/extras").then().statusCode(401);
        given().cookie(JwtService.COOKIE_NAME, ApiTestSupport.login("customer@kombo.com", "customer"))
                .contentType(ContentType.JSON).body("[]")
                .when().put("/api/v1/admin/extras/Burgers")
                .then().statusCode(403);
        // The extras of the burgers are still there
        given().cookie(JwtService.COOKIE_NAME, admin).queryParam("category", "Burgers")
                .when().get("/api/v1/admin/extras")
                .then().statusCode(200)
                .body("content", hasSize(3));
    }

    private static int productId(String name) {
        return given().queryParam("size", 50).when().get("/api/v1/products")
                .then().statusCode(200)
                .extract().path("content.find { it.name == '" + name + "' }.id");
    }
}
