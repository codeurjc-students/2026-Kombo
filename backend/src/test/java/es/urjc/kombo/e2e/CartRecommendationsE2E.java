package es.urjc.kombo.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

// A real Chrome browser: an anonymous user adds a recommended product from the cart page
class CartRecommendationsE2E extends E2ETestSupport {

    private static final By CART_COUNT = By.cssSelector("[data-testid='cart-count']");
    private static final By CART_LIST = By.cssSelector("[aria-label='Productos del carrito']");
    private static final By RECOMMENDED =
            By.cssSelector("section[aria-labelledby='recommendations-title'] .product-card h3");

    @Test
    void aRecommendedProductIsAddedToTheListOfTheCart() {
        driver.get(BASE_URL);
        click(By.linkText("Agua"));
        click(By.xpath("//button[normalize-space()='Añadir al carrito +']"));
        wait.until(ExpectedConditions.textToBe(CART_COUNT, "1"));
        clickInNavbar(By.cssSelector("a.nav-cart"));

        // Four products, and not the one of the cart
        wait.until(ExpectedConditions.numberOfElementsToBe(RECOMMENDED, 4));
        List<String> before = recommended();
        assertThat(before).doesNotContain("Agua");
        String name = before.get(0);

        // Every sample product has something to choose, so its window opens, as in the menu
        click(By.cssSelector("[aria-label='Añadir " + name + " al carrito']"));
        click(By.xpath("//div[@role='dialog']//button[starts-with(normalize-space(), 'Añadir al carrito')]"));

        // It goes to the list of the cart, and another product takes its place
        wait.until(ExpectedConditions.textToBePresentInElementLocated(CART_LIST, name));
        wait.until(ExpectedConditions.textToBe(CART_COUNT, "2"));
        wait.until(ExpectedConditions.numberOfElementsToBe(RECOMMENDED, 4));
        assertThat(recommended()).doesNotContain("Agua", name).containsAll(before.subList(1, 4));
        assertThat(driver.findElements(By.cssSelector("div[role='dialog'], .modal-backdrop"))).isEmpty();
    }

    @Test
    void anEmptyCartAlsoHasRecommendations() {
        driver.get(BASE_URL + "/cart");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("h1"), "Tu carrito está vacío"));
        wait.until(ExpectedConditions.numberOfElementsToBe(RECOMMENDED, 4));
        String name = recommended().get(0);

        click(By.cssSelector("[aria-label='Añadir " + name + " al carrito']"));
        click(By.xpath("//div[@role='dialog']//button[starts-with(normalize-space(), 'Añadir al carrito')]"));

        // The list of the cart takes the place of the message, and the recommendations follow below
        wait.until(ExpectedConditions.textToBePresentInElementLocated(CART_LIST, name));
        wait.until(ExpectedConditions.numberOfElementsToBe(RECOMMENDED, 4));
        assertThat(recommended()).doesNotContain(name);
    }

    private List<String> recommended() {
        return driver.findElements(RECOMMENDED).stream().map(WebElement::getText).toList();
    }
}
