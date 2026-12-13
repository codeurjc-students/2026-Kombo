package es.urjc.kombo.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;


// A real Chrome browser opens the home page and checks that the sample products are shown
class ProductListE2E extends E2ETestSupport {

    @Test
    void homePageShowsSampleProducts() {
        driver.get(BASE_URL);

        By grid = By.cssSelector("[data-testid='product-grid']");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(grid, "Hamburguesa clásica"));

        assertThat(driver.findElement(By.cssSelector(".navbar-brand img")).getAttribute("alt")).isEqualTo("Kombo");
        assertThat(driver.findElement(grid).getText())
                .contains("Hamburguesa clásica", "Hamburguesa de pollo", "Patatas fritas", "Refresco de cola");
    }

    // The menu shows the first 10 of the 13 sample products and the rest with "Más resultados"
    @Test
    void moreResultsShowsTheNextProducts() {
        driver.get(BASE_URL);

        By cards = By.cssSelector("article.product-card");
        wait.until(ExpectedConditions.numberOfElementsToBe(cards, 10));

        click(By.xpath("//button[normalize-space()='Más resultados']"));

        wait.until(ExpectedConditions.numberOfElementsToBe(cards, 13));
        assertThat(driver.findElements(By.xpath("//button[normalize-space()='Más resultados']"))).isEmpty();
    }

    // The "Kombos" category shows only the 4 sample combos
    @Test
    void categoryShowsOnlyItsProducts() {
        driver.get(BASE_URL);

        By cards = By.cssSelector("article.product-card");
        wait.until(ExpectedConditions.numberOfElementsToBe(cards, 10));

        click(By.xpath("//button[normalize-space()='Kombos']"));

        wait.until(ExpectedConditions.numberOfElementsToBe(cards, 4));
        // Names of the cards (the descriptions of the combos also name their products)
        assertThat(driver.findElements(By.cssSelector("article.product-card h3")))
                .extracting(WebElement::getText)
                .containsExactly("Kombo clásico", "Kombo de pollo", "Kombo familiar", "Kombo a tu gusto");
    }

    // The search shows the products whose name contains the text while the user writes, and can be combined
    // with a category
    @Test
    void searchShowsTheProductsWhoseNameContainsTheText() {
        driver.get(BASE_URL);

        By cards = By.cssSelector("article.product-card");
        wait.until(ExpectedConditions.numberOfElementsToBe(cards, 10));

        By search = By.cssSelector("input[aria-label='Buscar productos']");
        wait.until(ExpectedConditions.visibilityOfElementLocated(search)).sendKeys("pollo");

        wait.until(ExpectedConditions.numberOfElementsToBe(cards, 3));
        assertThat(driver.findElements(By.cssSelector("article.product-card h3")))
                .extracting(WebElement::getText)
                .containsExactly("Hamburguesa de pollo", "Nuggets de pollo", "Kombo de pollo");

        click(By.xpath("//button[normalize-space()='Kombos']"));

        wait.until(ExpectedConditions.numberOfElementsToBe(cards, 1));
        assertThat(driver.findElement(By.cssSelector("article.product-card h3")).getText()).isEqualTo("Kombo de pollo");
    }

    // The "Añadir" button of a card becomes a counter of the units in the cart, with "+" and "−". A burger can be
    // customized, so "Añadir" and "+" open the customization window (here it is added without changes).
    @Test
    void addButtonBecomesACounterOfTheUnitsInTheCart() {
        driver.get(BASE_URL);
        By dialogAdd = By.xpath("//div[@role='dialog']//button[starts-with(normalize-space(), 'Añadir al carrito')]");

        click(By.cssSelector("button[aria-label='Añadir Hamburguesa clásica al carrito']"));
        click(dialogAdd);
        By counter = By.cssSelector("[aria-label='Unidades de Hamburguesa clásica en el carrito']");
        wait.until(ExpectedConditions.textToBePresentInElementLocated(counter, "1"));
        click(By.cssSelector("[aria-label='Unidades de Hamburguesa clásica en el carrito'] "
                + "button[aria-label='Añadir Hamburguesa clásica al carrito']"));
        click(dialogAdd);
        wait.until(ExpectedConditions.textToBePresentInElementLocated(counter, "2"));

        click(By.cssSelector("button[aria-label='Quitar una unidad de Hamburguesa clásica']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(counter, "1"));
        click(By.cssSelector("button[aria-label='Quitar una unidad de Hamburguesa clásica']"));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(counter));
        assertThat(driver.findElements(By.cssSelector("button[aria-label='Añadir Hamburguesa clásica al carrito']")))
                .hasSize(1);
    }

}
