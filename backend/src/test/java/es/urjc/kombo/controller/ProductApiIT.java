package es.urjc.kombo.controller;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import java.math.BigDecimal;
import java.util.List;

import org.hibernate.engine.jdbc.proxy.BlobProxy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import es.urjc.kombo.TestcontainersConfiguration;
import es.urjc.kombo.model.Image;
import es.urjc.kombo.model.Product;
import es.urjc.kombo.repository.ProductRepository;

// System tests of the REST API: real server and database with the sample data
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ProductApiIT {

    @LocalServerPort
    private int port;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        ApiTestSupport.configureHttps(port);
    }

    @Test
    void getProductsReturnsTheFirstPageOfProducts() {
        given().when().get("/api/v1/products")
                .then().statusCode(200)
                .body("content.name", hasItems("Hamburguesa clásica", "Hamburguesa de pollo", "Patatas fritas", "Refresco de cola"))
                .body("page.number", equalTo(0))
                .body("page.size", equalTo(10));
    }

    @Test
    void getProductsFiltersByCategory() {
        given().queryParam("category", "Drinks")
                .when().get("/api/v1/products")
                .then().statusCode(200)
                .body("content.name", contains("Refresco de cola", "Refresco de naranja", "Agua"));
    }

    // The search ignores upper case and accents, and can be combined with the category
    @Test
    void getProductsSearchesByName() {
        given().queryParam("search", "CLASICA").queryParam("sort", "id")
                .when().get("/api/v1/products")
                .then().statusCode(200)
                .body("content.name", contains("Hamburguesa clásica"));
        given().queryParam("search", "pollo").queryParam("category", "Combos")
                .when().get("/api/v1/products")
                .then().statusCode(200)
                .body("content.name", contains("Kombo de pollo"));
    }

    // The 3 sample combos, 2 per page: the second page has the last one.
    // Other tests of this class add products, but never to the "Combos" category.
    @Test
    void getProductsReturnsTheRequestedPageOfACategory() {
        given().queryParam("category", "Combos").queryParam("page", 1).queryParam("size", 2)
                .when().get("/api/v1/products")
                .then().statusCode(200)
                .body("content.name", contains("Kombo familiar", "Kombo a tu gusto"))
                .body("page.number", equalTo(1))
                .body("page.totalElements", equalTo(4))
                .body("page.totalPages", equalTo(2));
    }

    // Recommendations of the cart, for anonymous users too: 4 products by default, never the ones of the cart. The
    // ones of the next page take the place of the excluded ones.
    @Test
    void getRecommendationsReturnsTheNextProductsWithoutTheOnesOfTheCart() {
        List<Integer> bestSelling = given().queryParam("size", 6)
                .when().get("/api/v1/products/recommendations")
                .then().statusCode(200)
                .body("content", hasSize(6))
                .extract().path("content.id");

        given().queryParam("exclude", bestSelling.subList(0, 2))
                .when().get("/api/v1/products/recommendations")
                .then().statusCode(200)
                .body("content.id", equalTo(bestSelling.subList(2, 6)))
                .body("page.size", equalTo(4))
                .body("page.number", equalTo(0));
    }

    @Test
    void getRecommendationsHasOnlyActiveProducts() {
        Product product = new Product("Hidden Test Burger", new BigDecimal("5.00"), "Test description", "Test");
        product.setActive(false);
        productRepository.save(product);

        given().queryParam("size", 100)
                .when().get("/api/v1/products/recommendations")
                .then().statusCode(200)
                .body("content.name", hasItem("Agua"))
                .body("content.name", not(hasItem("Hidden Test Burger")));
    }

    @Test
    void getRecommendationsWithAnInvalidIdReturns400() {
        given().queryParam("exclude", "abc")
                .when().get("/api/v1/products/recommendations")
                .then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void getProductReturnsTheProductDetail() {
        int id = given().queryParam("category", "Sides")
                .when().get("/api/v1/products")
                .then().extract().path("content[0].id");

        given().when().get("/api/v1/products/{id}", id)
                .then().statusCode(200)
                .body("name", equalTo("Patatas fritas"))
                .body("combo", equalTo(false));
    }

    // "Kombo clásico" of the sample data: a classic burger (a slot of a single option), a side and a drink to choose
    @Test
    void getProductOfAComboReturnsItsSlotsAndIngredients() {
        int id = given().queryParam("category", "Combos").queryParam("sort", "id")
                .when().get("/api/v1/products")
                .then().extract().path("content[0].id");

        given().when().get("/api/v1/products/{id}", id)
                .then().statusCode(200)
                .body("name", equalTo("Kombo clásico"))
                .body("customizable", equalTo(true))
                .body("combo", equalTo(true))
                .body("choiceGroups.name", contains("Hamburguesa", "Acompañamiento", "Bebida"))
                .body("choiceGroups.numberOfChoices", contains(1, 1, 1))
                .body("choiceGroups[0].options.name", contains("Hamburguesa clásica"))
                .body("choiceGroups[1].options.name", contains("Nuggets de pollo", "Patatas fritas"))
                .body("choiceGroups.defaultProduct.name", contains("Hamburguesa clásica", "Patatas fritas",
                        "Refresco de cola"))
                .body("ingredients.name", hasItems("Carne de ternera", "Patatas", "Refresco de cola"))
                .body("ingredients.find { it.name == 'Patatas' }.quantity", equalTo(150));
    }

    // The sample open kombo: a slot with two burgers and a slot with every active drink, with their default products
    @Test
    void getProductOfAnOpenKomboReturnsItsSlotsWithTheOptionsResolved() {
        int id = given().queryParam("category", "Combos").queryParam("size", 10)
                .when().get("/api/v1/products")
                .then().extract().path("content.find { it.name == 'Kombo a tu gusto' }.id");

        given().when().get("/api/v1/products/{id}", id)
                .then().statusCode(200)
                .body("customizable", equalTo(true))
                .body("sizes", contains("SMALL", "MEDIUM", "LARGE"))
                .body("choiceGroups.name", contains("Hamburguesa", "Bebida"))
                .body("choiceGroups[0].options.name", contains("Hamburguesa clásica", "Hamburguesa de pollo"))
                .body("choiceGroups[0].defaultProduct.name", equalTo("Hamburguesa clásica"))
                .body("choiceGroups[1].allDrinks", equalTo(true))
                .body("choiceGroups[1].options.name", hasItems("Agua", "Refresco de cola", "Refresco de naranja"))
                .body("choiceGroups[1].defaultProduct.name", equalTo("Refresco de cola"));
    }

    @Test
    void getProductThatDoesNotExistReturns404() {
        given().when().get("/api/v1/products/{id}", 999999)
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("status", equalTo(404))
                .body("title", equalTo("Not Found"))
                .body("detail", equalTo("Product 999999 not found"));
    }

    @Test
    void getProductWithAnInvalidIdReturns400() {
        given().when().get("/api/v1/products/abc")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("status", equalTo(400));
    }

    @Test
    void getProductImageReturnsTheImageWithItsContentType() {
        byte[] content = {10, 20, 30};
        Product product = new Product("Image Test Burger", new BigDecimal("5.00"), "Test description", "Test");
        product.setImage(new Image(BlobProxy.generateProxy(content), "image/jpeg", "Image Test Burger"));
        long id = productRepository.save(product).getId();

        byte[] body = given().when().get("/api/v1/products/{id}/image", id)
                .then().statusCode(200)
                .contentType("image/jpeg")
                .extract().asByteArray();

        assertThat(body).containsExactly(content);
    }

    @Test
    void getProductImageOfAProductWithoutImageReturns404() {
        Product product = new Product("No Image Burger", new BigDecimal("5.00"), "Test description", "Test");
        long id = productRepository.save(product).getId();

        given().when().get("/api/v1/products/{id}/image", id)
                .then().statusCode(404)
                .contentType("application/problem+json")
                .body("detail", equalTo("Product " + id + " has no image"));
    }
}
